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
            + " indexes.) To rebuild it with Docker, replace '<image>' with"
            + " the image this Kustvakt runs from, create the new index"
            + " directory on the host, run the indexer as its owner, and"
            + " then use the new index directory as the index: mkdir -p"
            + " '<new index directory>' && docker run --rm --user"
            + " \"$(id -u):$(id -g)\" -v '<directory with .json.gz"
            + " files>:/in:ro' -v '<new index directory>:/out' '<image>'"
            + " Krill-Indexer.jar -i /in -o /out";

    @Test
    public void newerIndex () {
        assertEquals("Kustvakt cannot use the index in /kustvakt/index:"
                + " it was built for a newer Kustvakt than Kustvakt 1.4.2"
                + " (with Krill 0.67.1). Upgrade Kustvakt, or rebuild the"
                + " index with the Krill-Indexer of Kustvakt 1.4.2 (with"
                + " Krill 0.67.1)." + DOCKER,
                SearchKrill.incompatibleIndex("/kustvakt/index",
                        new IndexFormatTooNewException("segments", 10, 0, 4),
                        "1.4.2", "0.67.1"));
    };


    @Test
    public void olderIndex () {
        assertEquals("Kustvakt cannot use the index in /kustvakt/index:"
                + " it was built for an older Kustvakt than Kustvakt 2.0"
                + " (with Krill 1.0). Rebuild the index with the"
                + " Krill-Indexer of Kustvakt 2.0 (with Krill 1.0), or"
                + " keep using the older Kustvakt." + DOCKER,
                SearchKrill.incompatibleIndex("/kustvakt/index",
                        new IndexFormatTooOldException("segments", 4, 9, 10),
                        "2.0", "1.0"));
    };
};
