import struct
import tempfile
import unittest
from pathlib import Path

from tools.inspect_mtra import parse


def make_mtra(type3_payload: bytes, *, segment_count: int = 2) -> bytes:
    data = bytearray(struct.pack("<2sH", b"MT", 5))
    data.extend(struct.pack("<HH16sI", 1, segment_count, bytes(range(16)), 0x12345678))
    data.extend(struct.pack("<H", 90))  # action frame count
    data.extend(type3_payload)
    if segment_count == 2:
        data.extend(b"\x01")  # following identity segment proves the Type 3 boundary
    data.extend(struct.pack("<H", 0))  # auxiliary record count
    data.extend(bytes(range(20)))  # fixed trailer
    return bytes(data)


class MtraType3Tests(unittest.TestCase):
    def parse_bytes(self, data: bytes):
        with tempfile.TemporaryDirectory() as directory:
            path = Path(directory) / "fixture.mtra"
            path.write_bytes(data)
            return parse(path)

    def test_type3_header_keyframes_angle_and_next_segment(self):
        payload = bytearray(b"\x03")
        payload.extend(struct.pack("<3hH", -123, 456, -789, 2))
        payload.extend(struct.pack("<Hhhh", 1, -2, 3, -4))
        payload.extend(struct.pack("<Hhhh", 7, -8, 9, -10))
        payload.extend(struct.pack("<h", -321))

        result = self.parse_bytes(make_mtra(bytes(payload)))
        self.assertTrue(result["fully_consumed"])
        self.assertEqual(result["segment_type_counts"], {"3": 1, "1": 1})
        segment = result["actions"][0]["segments"][0]
        self.assertEqual(segment["base_values_q4096"], [-123, 456, -789])
        self.assertEqual(segment["keyframes"], [(1, -2, 3, -4), (7, -8, 9, -10)])
        self.assertEqual(segment["angle_q4096_turns"], -321)
        self.assertEqual(result["actions"][0]["segments"][1]["type"], 1)

    def test_type3_zero_keyframes(self):
        payload = b"\x03" + struct.pack("<3hHh", 0, 0, 0, 0, 0)
        result = self.parse_bytes(make_mtra(payload, segment_count=1))
        self.assertTrue(result["fully_consumed"])
        segment = result["actions"][0]["segments"][0]
        self.assertEqual(segment["keyframes"], [])
        self.assertEqual(segment["angle_q4096_turns"], 0)


if __name__ == "__main__":
    unittest.main()
