import importlib.util
import pathlib
import unittest
p = pathlib.Path(__file__).with_name('install-overlay.py')
spec = importlib.util.spec_from_file_location('overlay', p)
m = importlib.util.module_from_spec(spec); spec.loader.exec_module(m)
class OverlayTest(unittest.TestCase):
    def test_patch(self):
        result = m.patch('    this.tickRegion(tickCount, tickStart, scheduledEnd);\n')
        self.assertIn('finally {', result)
        self.assertEqual(result.count('this.tickRegion('), 1)
    def test_no_match(self):
        with self.assertRaises(ValueError): m.patch('nothing')
    def test_multiple(self):
        line = '    this.tickRegion(tickCount, tickStart, scheduledEnd);\n'
        with self.assertRaises(ValueError): m.patch(line*2)
    def test_reapply(self):
        with self.assertRaises(ValueError): m.patch(m.patch('    this.tickRegion(tickCount, tickStart, scheduledEnd);\n'))
if __name__ == '__main__': unittest.main()
