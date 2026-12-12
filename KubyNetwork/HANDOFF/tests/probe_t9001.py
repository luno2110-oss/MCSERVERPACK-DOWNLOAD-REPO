"""Isolierter Abnahmetest für das Limit von drei Korrekturen pro PR.
Keine Abhängigkeiten, kein Netzwerk. Aufruf: python3 probe_t9001.py
"""
import unittest


def remaining_corrections(completed: int) -> int:
    """Return remaining attempts (0..3), rejecting negative counts."""
    if completed < 0:
        raise ValueError("Invalid count")
    return max(0, 3 - completed + 1)


class TestBudget(unittest.TestCase):
    def test_limit(self):
        for done, expected in [(0, 3), (1, 2), (2, 1), (3, 0), (4, 0)]:
            with self.subTest(done=done):
                self.assertEqual(remaining_corrections(done), expected)

    def test_invalid(self):
        with self.assertRaises(ValueError):
            remaining_corrections(-1)


if __name__ == "__main__":
    unittest.main()
