package de.ids_mannheim.korap.web;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.apache.lucene.index.IndexFormatTooNewException;
import org.apache.lucene.index.IndexFormatTooOldException;
import org.junit.jupiter.api.Test;

/**
 * The log message for administrators about an index of an
 * incompatible Krill version.
 */
public class IncompatibleIndexMessageTest {

    // The image is a placeholder: the Maven version does not identify it
    private static final String DOCKER = " (Kustvakt versions with Krill"
            + " 1.0 or later and earlier versions cannot use each other's"
            + " indexes.) With Docker, replace '<image>' with the image this"
            + " Kustvakt runs from and run it as the owner of the index"
            + " directories.";

    @Test
    public void newerIndex () {
        assertEquals("Kustvakt cannot use the index in /kustvakt/index:"
                + " it was built for a newer Kustvakt than Kustvakt 1.4.2"
                + " (with Krill 0.67.1). Upgrade Kustvakt, or rebuild the"
                + " index with the Krill-Indexer of Kustvakt 1.4.2 (with"
                + " Krill 0.67.1)." + DOCKER + " To rebuild the index to"
                + " <index>-krill-0.67.1 next to it: mkdir -p '<directory with"
                + " the index>/<index>-krill-0.67.1' && docker run --rm --user"
                + " \"$(id -u):$(id -g)\" -v '<directory with .json.gz"
                + " files>:/in:ro' -v '<directory with the"
                + " index>/<index>-krill-0.67.1:/out' '<image>'"
                + " Krill-Indexer.jar -i /in -o /out",
                SearchKrill.incompatibleIndex("/kustvakt/index",
                        new IndexFormatTooNewException("segments", 10, 0, 4),
                        "1.4.2", "0.67.1"));
    };


    @Test
    public void olderIndex () {
        // The index upgrade tool comes first, as the KorAP JSON files
        // of an index are often gone
        assertEquals("Kustvakt cannot use the index in /kustvakt/index:"
                + " it was built for an older Kustvakt than Kustvakt 2.0.1"
                + " (with Krill 1.0.2). Upgrade the index with the index"
                + " upgrade tool of Krill (see"
                + " https://github.com/KorAP/Krill#upgrading-to-krill-10),"
                + " rebuild the index with the Krill-Indexer of Kustvakt"
                + " 2.0.1 (with Krill 1.0.2) from its KorAP JSON files, or"
                + " keep using the older Kustvakt." + DOCKER
                + " To upgrade the index to <index>-krill-1.0 next to it (this"
                + " takes about twice its size on disk while it runs, and"
                + " three hours for an index of 1 billion tokens on 12"
                + " cores): docker run --rm --user \"$(id -u):$(id -g)\" -v"
                + " '<directory with the index>:/data' '<image>'"
                + " krill-index-upgrade.jar upgrade '/data/<index>' -- then"
                + " use '<directory with the index>/<index>-krill-1.0' as the"
                + " index. To rebuild the index from its KorAP JSON files"
                + " instead: mkdir -p '<directory with the"
                + " index>/<index>-krill-1.0' && docker run --rm --user"
                + " \"$(id -u):$(id -g)\" -v '<directory with .json.gz"
                + " files>:/in:ro' -v '<directory with the"
                + " index>/<index>-krill-1.0:/out' '<image>' Krill-Indexer.jar"
                + " -i /in -o /out",
                SearchKrill.incompatibleIndex("/kustvakt/index",
                        new IndexFormatTooOldException("segments", 4, 9, 10),
                        "2.0.1", "1.0.2"));
    };
};
