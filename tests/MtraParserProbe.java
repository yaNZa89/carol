package com.yanza.monsterhunter;

import java.io.FileInputStream;
import java.io.IOException;

/** CI probe: parse every preserved MTRA and assert the known v5 inventory. */
public final class MtraParserProbe {
    public static void main(String[] args) throws Exception {
        int parsed = 0, unsupportedV4 = 0;
        int actions = 0, segmentInstances = 0, type3Segments = 0, keyframes = 0;
        for (String path : args) {
            try (FileInputStream input = new FileInputStream(path)) {
                MtraFile file = MtraFile.read(input);
                parsed++;
                actions += file.actionCount;
                segmentInstances += file.actionCount * file.segmentCount;
                for (MtraFile.Action action : file.actions) {
                    if (action.segments.length != file.segmentCount)
                        throw new AssertionError(path + ": action segment count mismatch");
                    for (MtraFile.Segment segment : action.segments) {
                        if (segment.type == 3) {
                            type3Segments++;
                            keyframes += segment.type3.keyframes.length;
                        }
                    }
                }
            } catch (IOException error) {
                if (error.getMessage() != null
                        && error.getMessage().startsWith("unsupported MTRA version 4")) {
                    unsupportedV4++;
                } else {
                    throw error;
                }
            }
        }
        if (args.length != 11 || parsed != 10 || unsupportedV4 != 1
                || actions != 110 || segmentInstances != 5859
                || type3Segments != 104 || keyframes != 564) {
            throw new AssertionError("Unexpected MTRA inventory: files=" + args.length
                    + " parsedV5=" + parsed + " unsupportedV4=" + unsupportedV4
                    + " actions=" + actions + " segmentInstances=" + segmentInstances
                    + " type3=" + type3Segments + " keyframes=" + keyframes);
        }
        System.out.println("Native MTRA reader passed: " + parsed + " v5 files, "
                + actions + " actions, " + segmentInstances + " segment instances, "
                + type3Segments + " Type 3 segments, " + keyframes
                + " keyframes; one v4 file rejected explicitly.");
    }
}
