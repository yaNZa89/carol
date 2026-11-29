package com.yanza.monsterhunter;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;

/** Strict reader for the verified Mascot Capsule MTRA v5 container. */
public final class MtraFile {
    public static final int VERSION = 5;
    private static final int MAX_ACTIONS = 4096;
    private static final int MAX_SEGMENTS = 4096;
    private static final int MAX_RECORDS = 100000;

    public final int version, actionCount, segmentCount;
    public final byte[] opaqueHeader, trailer;
    public final long headerWord;
    public final Action[] actions;

    private MtraFile(int version, int actionCount, int segmentCount,
            byte[] opaqueHeader, long headerWord, Action[] actions, byte[] trailer) {
        this.version = version;
        this.actionCount = actionCount;
        this.segmentCount = segmentCount;
        this.opaqueHeader = opaqueHeader;
        this.headerWord = headerWord;
        this.actions = actions;
        this.trailer = trailer;
    }

    public static MtraFile read(InputStream input) throws IOException {
        if (input == null) throw new IOException("MTRA input is null");
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        byte[] chunk = new byte[8192];
        int count;
        while ((count = input.read(chunk)) != -1) output.write(chunk, 0, count);
        return parse(output.toByteArray());
    }

    public static MtraFile parse(byte[] data) throws IOException {
        if (data == null) throw new IOException("MTRA data is null");
        Reader r = new Reader(data);
        if (r.u8() != 'M' || r.u8() != 'T') throw new IOException("invalid MTRA signature");
        int version = r.u16();
        if (version != VERSION) throw new IOException("unsupported MTRA version " + version);
        int actionCount = r.u16(), segmentCount = r.u16();
        if (actionCount > MAX_ACTIONS || segmentCount > MAX_SEGMENTS)
            throw new IOException("unreasonable MTRA action/segment count");
        byte[] opaque = r.bytes(16);
        long headerWord = r.u32();
        Action[] actions = new Action[actionCount];

        for (int ai = 0; ai < actionCount; ai++) {
            int frameCount = r.u16();
            Segment[] segments = new Segment[segmentCount];
            for (int si = 0; si < segmentCount; si++) segments[si] = readSegment(r, si);
            int auxCount = r.count("auxiliary record");
            actions[ai] = new Action(ai, frameCount, segments, r.records(auxCount, 3));
        }
        byte[] trailer = r.bytes(20);
        if (r.remaining() != 0) throw new IOException("MTRA has " + r.remaining() + " trailing bytes");
        return new MtraFile(version, actionCount, segmentCount, opaque, headerWord, actions, trailer);
    }

    private static Segment readSegment(Reader r, int index) throws IOException {
        int type = r.u8();
        Segment s = new Segment(index, type);
        switch (type) {
            case 0:
                s.matrix = r.records(3, 4);
                break;
            case 1:
                s.identity = true;
                break;
            case 2:
                s.translation = r.records(r.count("translation"), 4);
                s.scale = r.records(r.count("scale"), 4);
                s.rotation = r.records(r.count("rotation"), 4);
                s.roll = r.records(r.count("roll"), 2);
                break;
            case 3:
                s.type3 = new Type3Data();
                s.type3.base = new short[] { r.s16(), r.s16(), r.s16() };
                int n = r.count("Type 3 keyframe");
                r.requireRecords(n, 8);
                s.type3.keyframes = new Keyframe[n];
                for (int i = 0; i < n; i++)
                    s.type3.keyframes[i] = new Keyframe(r.u16(), r.s16(), r.s16(), r.s16());
                s.type3.angle = r.s16();
                break;
            case 4:
                s.type4First = r.records(r.count("Type 4 first"), 4);
                s.type4Second = r.records(r.count("Type 4 second"), 2);
                break;
            case 5:
                s.type5 = r.records(r.count("Type 5"), 4);
                break;
            case 6:
                s.type6First = r.records(r.count("Type 6 first"), 4);
                s.type6Second = r.records(r.count("Type 6 second"), 4);
                s.type6Third = r.records(r.count("Type 6 third"), 2);
                break;
            default:
                throw new IOException("unknown MTRA segment type " + type + " at segment index " + index);
        }
        return s;
    }

    public static final class Action {
        public final int index, frameCount;
        /** Array position is preserved; bone-ID equivalence remains a separate validation. */
        public final Segment[] segments;
        public final int[][] auxiliary;
        private Action(int index, int frameCount, Segment[] segments, int[][] auxiliary) {
            this.index = index; this.frameCount = frameCount;
            this.segments = segments; this.auxiliary = auxiliary;
        }
    }

    public static final class Segment {
        public final int index, type;
        public boolean identity;
        public int[][] matrix, translation, scale, rotation, roll;
        public Type3Data type3;
        public int[][] type4First, type4Second, type5, type6First, type6Second, type6Third;
        private Segment(int index, int type) { this.index = index; this.type = type; }
    }

    public static final class Type3Data {
        /** Three signed 12.12 fixed-point base values; semantic labels are unresolved. */
        public short[] base;
        /** Each keyframe stores an unsigned frame index and three signed quantized values. */
        public Keyframe[] keyframes;
        /** Signed 16-bit angle in 1/4096-turn units. */
        public short angle;
    }

    public static final class Keyframe {
        public final int frameIndex;
        public final short x, y, z;
        private Keyframe(int frameIndex, short x, short y, short z) {
            this.frameIndex = frameIndex; this.x = x; this.y = y; this.z = z;
        }
    }

    private static final class Reader {
        private final byte[] data;
        private int offset;
        Reader(byte[] data) { this.data = data; }
        int remaining() { return data.length - offset; }
        void require(int size) throws IOException {
            if (size < 0 || size > remaining())
                throw new IOException("truncated MTRA at 0x" + Integer.toHexString(offset)
                        + ", need " + size + " bytes");
        }
        void requireRecords(int count, int width) throws IOException {
            long size = (long) count * (long) width;
            if (count < 0 || size > Integer.MAX_VALUE) throw new IOException("record size overflow");
            require((int) size);
        }
        byte[] bytes(int size) throws IOException {
            require(size);
            byte[] out = new byte[size];
            System.arraycopy(data, offset, out, 0, size);
            offset += size;
            return out;
        }
        int u8() throws IOException { require(1); return data[offset++] & 0xff; }
        int u16() throws IOException {
            require(2);
            int value = (data[offset] & 0xff) | ((data[offset + 1] & 0xff) << 8);
            offset += 2;
            return value;
        }
        short s16() throws IOException { return (short) u16(); }
        long u32() throws IOException {
            require(4);
            long value = (data[offset] & 0xffL) | ((data[offset + 1] & 0xffL) << 8)
                    | ((data[offset + 2] & 0xffL) << 16) | ((data[offset + 3] & 0xffL) << 24);
            offset += 4;
            return value;
        }
        int count(String label) throws IOException {
            int value = u16();
            if (value > MAX_RECORDS) throw new IOException("unreasonable " + label + " count " + value);
            return value;
        }
        int[][] records(int count, int fields) throws IOException {
            if (count > MAX_RECORDS) throw new IOException("unreasonable record count " + count);
            requireRecords(count, fields * 2);
            int[][] out = new int[count][fields];
            for (int i = 0; i < count; i++)
                for (int j = 0; j < fields; j++) out[i][j] = u16();
            return out;
        }
    }
}
