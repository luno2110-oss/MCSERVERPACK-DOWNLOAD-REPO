"""Kuby capture lab. Local video to calibrated visual hull. Python 3.10+, numpy, ffmpeg."""
import argparse
import json
import subprocess as sp
from pathlib import Path
import uuid
import numpy as np


def write_json(path, data):
    path.write_text(json.dumps(data, indent=2, allow_nan=False), encoding="utf-8")


def ff(*args, data=None):
    return sp.run(["ffmpeg", "-nostdin", "-v", "error", *map(str, args)],
                  input=data, stdout=sp.PIPE, check=True).stdout


def png(path, rgb):
    h, w = rgb.shape[:2]
    ff("-f", "rawvideo", "-pix_fmt", "rgb24", "-s", f"{w}x{h}",
       "-i", "-", "-frames:v", 1, "-y", path, data=rgb.astype("uint8").tobytes())


def probe(path):
    if not path.is_file():
        raise ValueError(f"Missing file: {path}")
    meta = json.loads(sp.check_output(["ffprobe", "-v", "error", "-select_streams", "v:0",
        "-show_entries", "stream=width,height,avg_frame_rate:format=duration", "-of", "json", str(path.resolve())]))
    return meta["streams"][0] | meta.get("format", {})


def read(path):
    m = probe(path)
    buf = ff("-noautorotate", "-i", path.resolve(), "-frames:v", 1, "-pix_fmt", "rgb24", "-f", "rawvideo", "-")
    return np.frombuffer(buf, np.uint8).reshape(m["height"], m["width"], 3)


def index(video, out, start, seconds, count):
    """Select a sharp candidate per time bin. Frame time from FFmpeg showinfo."""
    import re
    meta = probe(video)
    if not 0 < seconds <= 3600 or not 1 <= count <= 120 or not start >= 0:
        raise ValueError("Check interval and frame count")
    w = 320
    h = round(w * meta["height"] / meta["width"])
    if not 2 <= h <= 960:
        raise ValueError("Unsupported aspect ratio")
    cmd = ["ffmpeg", "-nostdin", "-v", "info", "-ss", str(start), "-noautorotate", "-i",
           str(video.resolve()), "-t", str(seconds), "-an", "-vf",
           f"trim=duration={seconds},fps={min(30,count*6/seconds):.8f}:round=up,scale={w}:{h},format=rgb24,showinfo",
           "-f", "rawvideo", "-"]
    # Bounded by six RGB thumbnails per time bin, not by input resolution.
    run = sp.run(cmd, capture_output=True, check=True)
    frames = np.frombuffer(run.stdout, np.uint8).reshape(-1,h,w,3)
    times = re.findall(rb"pts_time:\s*([0-9.e+-]+)", run.stderr)
    best = {}
    prev = None
    for i, frame in enumerate(frames):
        t = float(times[i])
        gray = frame.mean(axis=2)
        sharp = sum(np.abs(np.diff(gray,axis=k)).mean() for k in (0,1))
        delta = 0 if prev is None else np.abs(gray-prev).mean()
        prev = gray
        k = min(count-1, int(t*count/seconds))
        if k not in best or sharp > best[k][0]:
            best[k] = (float(sharp), start+t, frame, float(delta))
    if not best:
        raise ValueError("No frames. Check interval.")
    sheet = np.zeros((((len(best)+3)//4)*h, 4*w,3), np.uint8)
    views = []
    for i, (sharp,t,frame,delta) in enumerate(best.values()):
        row,col = divmod(i,4)
        sheet[row*h:(row+1)*h,col*w:(col+1)*w] = frame
        name = f"view_{i:03}.png"
        views.append(dict(image=name, mask=f"mask_{i:03}.png", seconds=t,
                          edge_score=sharp, change=delta, role="skip", points=[]))
    png(out/"contact.png", sheet)
    write_json(out/"views.json", dict(source=meta, grid=[32,32,32], views=views))
    print(len(views), "candidates. Set roles, masks and landmarks in views.json.")


def calibrate(points):
    """Normalized DLT, world XYZ to pixels uv (pixel centers at integer coords)."""
    pts = np.asarray(points, float)
    if pts.ndim != 2 or pts.shape[1]!=5 or len(pts)<6 or not np.isfinite(pts).all():
        raise ValueError("Need >=6 non-coplanar XYZuv correspondences per view")
    def norm(a):
        s = a.std()
        if s < 1e-8:
            raise ValueError("Degenerate landmarks")
        T = np.eye(a.shape[1]+1)
        T[:-1,-1] = -a.mean(axis=0)
        T[:-1] /= s
        return np.c_[a,np.ones(len(a))] @ T.T, T
    X,T = norm(pts[:,:3])
    uv,U = norm(pts[:,3:])
    Z = np.zeros_like(X)
    A = np.vstack([np.c_[X,Z,-X*uv[:,0:1]], np.c_[Z,X,-X*uv[:,1:2]]])
    _,S,V = np.linalg.svd(A,full_matrices=False)
    if S[-2] < S[0]*1e-7:
        raise ValueError("Degenerate camera. Pick landmarks on more faces.")
    P = np.linalg.inv(U) @ V[-1].reshape(3,4) @ T
    proj = np.c_[pts[:,:3],np.ones(len(pts))] @ P.T
    if np.median(proj[:,2]) < 0:
        P,proj = -P,-proj
    if np.min(proj[:,2]) <= 0:
        raise ValueError("Landmarks behind camera")
    rms = float(np.sqrt(np.mean(np.sum((proj[:,:2]/proj[:,2:] - pts[:,3:])**2,axis=1))))
    if rms > 2:
        raise ValueError(f"Calibration error {rms:.2f} px exceeds 2 px")
    return P,rms


def mask_for(cfg, item):
    root = cfg.parent.resolve()
    target = (root/item["mask"]).resolve()
    if not target.is_relative_to(root):
        raise ValueError("Mask outside project")
    m = read(target)[:,:,0] >= 128
    if not m.any() or m[0].any() or m[-1].any() or m[:,0].any() or m[:,-1].any():
        raise ValueError("Empty or clipped silhouette")
    return m


def boxes(grid):
    left = grid.copy()
    result = []
    for p in np.argwhere(grid):
        if not left[tuple(p)]:
            continue
        end = p+1
        for axis in (0,2,1):
            while end[axis]<grid.shape[axis]:
                test = end.copy()
                test[axis]+=1
                if not left[tuple(map(slice,p,test))].all():
                    break
                end = test
        left[tuple(map(slice,p,end))] = False
        result.append((p.tolist(),end.tolist()))
    return result


def blockbench(parts, out):
    import base64
    swatch = ff("-f","lavfi","-i","color=c=0xb9cfe5:s=16x16","-frames:v",1,
                "-c:v","png","-f","image2pipe","-")
    material = dict(name="placeholder.png", id="0", uuid=str(uuid.uuid5(uuid.NAMESPACE_URL,"kuby-placeholder")),
                    width=16,height=16,uv_width=16,uv_height=16,internal=True,mode="bitmap",
                    source="data:image/png;base64,"+base64.b64encode(swatch).decode("ascii"))
    elems = []
    for i,(a,b) in enumerate(parts):
        faces = {k:dict(uv=[0,0,16,16],texture=0) for k in
                 ("north","south","west","east","up","down")}
        elems.append({"name":f"part_{i:03}", "type":"cube", "uuid":str(uuid.uuid5(uuid.NAMESPACE_URL,str((a,b)))),
                      "from":a,"to":b,"origin":a,"faces":faces,"box_uv":False})
    write_json(out/"hull.bbmodel", dict(meta=dict(format_version="4.10",model_format="free",box_uv=False),
               name="Kuby hull",resolution=dict(width=16,height=16),elements=elems,
               outliner=[e["uuid"] for e in elems],textures=[material]))


def render(P, shape, parts):
    """Ray / box intersection, no mesh renderer required."""
    h,w = shape
    origin = -np.linalg.solve(P[:,:3],P[:,3])
    result = np.zeros((h,w),bool)
    inv = np.linalg.inv(P[:,:3])
    for y in range(0,h,64):
        v,u = np.mgrid[y:min(h,y+64),:w]
        d = np.stack([u,v,np.ones_like(u)],axis=-1) @ inv.T
        d[np.abs(d)<1e-14] = 1e-14
        for lo,hi in parts:
            a,b = (lo-origin)/d,(hi-origin)/d
            hit = np.maximum(0,np.minimum(a,b).max(-1)) < np.maximum(a,b).min(-1)
            result[y:y+len(v)] |= hit
    return result


def solve(cfg,out):
    conf = json.loads(cfg.read_text(encoding="utf-8-sig"))
    dims = conf["grid"]
    if len(dims)!=3 or not all(type(v)==int and 1<=v<=128 for v in dims):
        raise ValueError("Grid axes must be 1..128")
    views = []
    for i,item in enumerate(conf["views"]):
        if item["role"] not in ("fit","check"):
            continue
        P,rms = calibrate(item["points"])
        views.append((i,item["role"],P,rms,item))
    train = [v for v in views if v[1]=="fit"]
    if len(train)<3 or len(train)==len(views):
        raise ValueError("Need >=3 fit views and >=1 independent check view")
    centers = np.array([-np.linalg.solve(P[:,:3],P[:,3]) for _,_,P,_,_ in views])
    directions = centers-np.array(dims)/2
    directions /= np.linalg.norm(directions,axis=1,keepdims=True)
    ids = [j for j,v in enumerate(views) if v[1]=="fit"]
    if not np.isfinite(directions).all() or np.linalg.svd(directions[ids],compute_uv=False)[1]<0.2:
        raise ValueError("Need more distinct viewing directions")
    grid = np.ones(dims,bool)
    report = []
    for j,(i,role,P,rms,item) in enumerate(views):
        row = dict(index=i,role=role,rms_px=rms,projection=P.tolist())
        report.append(row)
        if role=="check":
            if np.max(directions[ids] @ directions[j])>0.999:
                raise ValueError("Check angle duplicates a fit angle")
            continue
        m = mask_for(cfg,item)
        pos = np.argwhere(grid)
        q = (pos+.5) @ P[:,:3].T + P[:,3]
        if (q[:,2]<=0).any():
            raise ValueError("Grid crosses camera")
        x,y = np.rint(q[:,:2]/q[:,2:]).astype(int).T
        ok = (x>=0)&(x<m.shape[1])&(y>=0)&(y<m.shape[0])
        ok[ok] = m[y[ok],x[ok]]
        grid[tuple(pos[~ok].T)] = False
        if not grid.any():
            raise ValueError(f"Empty intersection at view {i}")
    # A center can pass at a silhouette edge even when a large part of
    # its cube protrudes. Test inset corners on fit views only.
    from itertools import product
    candidates = np.argwhere(grid)
    misses = np.zeros(len(candidates), int)
    for _,_,P,_,item in train:
        m = mask_for(cfg,item)
        outside = np.zeros(len(candidates),bool)
        for offset in product((.15,.85),repeat=3):
            q = (candidates+offset) @ P[:,:3].T + P[:,3]
            x,y = np.rint(q[:,:2]/q[:,2:]).astype(int).T
            valid = (q[:,2]>0)&(x>=0)&(x<m.shape[1])&(y>=0)&(y<m.shape[0])
            valid[valid] = m[y[valid],x[valid]]
            outside |= ~valid
        misses += outside
    grid[tuple(candidates[misses > len(train)//10].T)] = False
    if not grid.any():
        raise ValueError("No complete voxels. Check scale and masks")
    parts = boxes(grid)
    comparisons = []
    for row,(i,role,P,_,item) in zip(report,views):
        if role=="check":
            m = mask_for(cfg,item)
            pred = render(P,m.shape,parts)
            row["iou"] = float((m&pred).sum()/(m|pred).sum())
            overlay = np.array([[16,22,32],[245,100,96],[66,196,250],[235,242,250]],np.uint8)
            comparison = overlay[m.astype(int)+2*pred]
            png(out/f"check_{i:03}.png",comparison)
            if len(comparisons)<4:
                # Keep the contact strip small even for UHD input.
                step = max(1,int(np.ceil(m.shape[1]/420)))
                comparisons.append(np.hstack([overlay[3*m[::step,::step].astype(int)],
                    overlay[3*pred[::step,::step].astype(int)],comparison[::step,::step]]))
    if len({c.shape[1] for c in comparisons})==1:
        png(out/"comparison.png",np.vstack(comparisons))
    blockbench(parts,out)
    write_json(out/"report.json", dict(voxels=int(grid.sum()),cuboids=len(parts),views=report))
    print(int(grid.sum()),"voxels,",len(parts),"cuboids. Check IoU:",[round(r['iou'],4) for r in report if 'iou' in r])
    return grid


def extract(video,cfg,key,tolerance):
    meta = probe(video)
    conf = json.loads(cfg.read_text(encoding="utf-8-sig"))
    if meta!=conf["source"]:
        raise ValueError("Source metadata mismatch")
    for i,item in enumerate(conf["views"]):
        if item["role"] not in ("fit","check"):
            continue
        path = cfg.parent/f"view_{i:03}.png"
        if path.exists():
            raise FileExistsError(path)
        ff("-ss",item["seconds"],"-noautorotate","-i",video.resolve(),"-frames:v",1,"-n",path)
        if not path.exists():
            raise ValueError("Frame unavailable")
        if key:
            target = cfg.parent/f"mask_{i:03}.png"
            if target.exists():
                raise FileExistsError(target)
            bg = np.array(list(bytes.fromhex(key))).reshape(1,1,3)
            m = np.max(np.abs(read(path).astype(int)-bg),axis=-1)>tolerance
            png(target,np.repeat(m[:,:,None],3,axis=2)*255)


def demo(out):
    from itertools import product
    dims = [16,16,16]
    truth = [([2,1,3],[14,4,13]),([4,4,5],[11,12,11]),([4,12,5],[8,15,11]),
             ([11,7,6],[15,10,9])]
    h,w = 216,320
    frames, points = [], []
    xyz = np.array(list(product([4,11],[4,12],[5,11])))
    for i in range(16):
        a = i*np.pi/8+.07
        c = np.array([8,8,8])+[36*np.sin(a),[4,14,-10,8][i%4],36*np.cos(a)]
        f = (8-c)/np.linalg.norm(8-c)
        right = np.cross(f,[0,1,0])
        right /= np.linalg.norm(right)
        R = np.array([right,np.cross(f,right),f])
        P = np.array([[392,0,159.5],[0,392,107.5],[0,0,1]]) @ R @ np.c_[np.eye(3),-c]
        q = np.c_[xyz,np.ones(len(xyz))] @ P.T
        points.append(np.c_[xyz,(q[:,:2]/q[:,2:]).round(2)].tolist())
        m = render(P,(h,w),truth)
        frames.append(np.where(m[:,:,None],[245,166,60],[0,255,0]).astype(np.uint8))
    video = out/"demo.mp4"
    ff("-f","rawvideo","-pix_fmt","rgb24","-s",f"{w}x{h}","-r",4,"-i","-","-c:v","libx264",
       "-crf",16,"-pix_fmt","yuv420p","-y",video,data=np.stack(frames).tobytes())
    index(video,out,0,4,16)
    cfg = out/"views.json"
    d = json.loads(cfg.read_text())
    d["grid"] = dims
    for v in d["views"]:
        j = round(v["seconds"]*4)
        v.update(points=points[j],role="check" if j in (1,6,11,12) else "fit",seconds=j/4)
    write_json(cfg,d)
    extract(video,cfg,"00ff00",100)
    grid = solve(cfg,out)
    expected = np.zeros(dims,bool)
    for a,b in truth:
        expected[tuple(map(slice,a,b))] = True
    restored = np.zeros(dims,int)
    for e in json.loads((out/"hull.bbmodel").read_text())["elements"]:
        restored[tuple(map(slice,e["from"],e["to"]))] += 1
    if not np.array_equal(grid,restored):
        raise AssertionError("Blockbench cuboids differ from grid")
    scores = [v["iou"] for v in json.loads((out/"report.json").read_text())["views"] if "iou" in v]
    if len(scores)!=4 or min(scores)<.85:
        raise AssertionError(scores)
    volume_iou = float((grid&expected).sum()/(grid|expected).sum())
    write_json(out/"benchmark.json",dict(volume_iou=volume_iou,expected=int(expected.sum()),
        extra=int((grid&~expected).sum()),missing=int((expected&~grid).sum()),check_iou=scores))
    if volume_iou<.93:
        raise AssertionError("Volume regression")
    print("3D IoU",volume_iou,
          "extra",int((grid&~expected).sum()),"missing",int((expected&~grid).sum()))


if __name__=="__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    subs = parser.add_subparsers(dest="cmd",required=True)
    for command in ["demo","index","extract","solve"]:
        sub = subs.add_parser(command)
        if command in ("index","extract"):
            sub.add_argument("video",type=Path)
        if command in ("extract","solve"):
            sub.add_argument("manifest",type=Path)
        if command!="extract":
            sub.add_argument("out",type=Path)
        if command=="index":
            sub.add_argument("--start",type=float,default=0)
            sub.add_argument("--seconds",type=float,required=True)
            sub.add_argument("--count",type=int,default=24)
        if command=="extract":
            sub.add_argument("--key",help="Flat background RRGGBB")
            sub.add_argument("--tolerance",type=int,default=70)
    args = parser.parse_args()
    if args.cmd!="extract":
        args.out.mkdir(parents=True,exist_ok=False)
    if args.cmd=="demo":
        demo(args.out)
    elif args.cmd=="index":
        index(args.video,args.out,args.start,args.seconds,args.count)
    elif args.cmd=="extract":
        extract(args.video,args.manifest,args.key,args.tolerance)
    else:
        solve(args.manifest,args.out)
