import json
import tempfile
import unittest
from pathlib import Path
from convert_toki_playlist_backup import convert

class ConverterTests(unittest.TestCase):
    def test_metadata_only_duplicate_names_safe(self):
        with tempfile.TemporaryDirectory() as tmp:
            base = Path(tmp)
            source = base / "backup.json"
            item = {"name":"../Demo", "tracks":[{"title":"Sample title","artist":"Example artist","originId":"42","url":"https://example.invalid", "lyric":"excluded"},{"title":""}]}
            source.write_text(json.dumps({"version":1,"sections":{"playlists":{"data":{"items":[item,item]}},"settings":{"password":"excluded"}}}))
            report = convert(source, base / "out")
            self.assertEqual([x["track_metadata"] for x in report], [1,1])
            self.assertEqual([x["missing_titles"] for x in report], [1,1])
            outputs=list((base/"out").glob("*.csv"))
            self.assertEqual(len(outputs),2)
            for f in outputs:
                data=f.read_text()
                self.assertIn("Sample title,Example artist",data)
                self.assertNotIn("excluded",data)
                self.assertNotIn("https://",data)
            with self.assertRaises(ValueError):
                convert(source, base / "out")
    def test_unknown_schema(self):
        with tempfile.TemporaryDirectory() as tmp:
            base=Path(tmp)
            source=base/"a.json"
            source.write_text('{"version":2}')
            with self.assertRaises(ValueError):
                convert(source,base/"out")
            self.assertFalse((base/"out").exists())
if __name__=="__main__":
    unittest.main()
