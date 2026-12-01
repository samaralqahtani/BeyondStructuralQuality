public static void copyResource(Resource source, Resource dest,
                        FilterSetCollection filters, Vector filterChains,
                        boolean overwrite, boolean preserveLastModified,
                                boolean append,
                                String inputEncoding, String outputEncoding,
                                Project project, boolean force)
    throws IOException {
    if (!(overwrite || SelectorUtils.isOutOfDate(source, dest, FileUtils.getFileUtils()
            .getFileTimestampGranularity()))) {
        return;
    }
    
    final boolean filterSetsAvailable = (filters != null && filters.hasFilters());
    final boolean filterChainsAvailable = (filterChains != null && filterChains.size() > 0);

    if (needsSpecialHandling(dest, force)) {
        handleReadOnlyDestination(dest, force);
    }

    if (filterSetsAvailable) {
        copyWithFilterSets(source, dest, filters, filterChains, 
                          inputEncoding, outputEncoding, project);
    } else if (requiresTextProcessing(filterChains, inputEncoding, outputEncoding)) {
        copyAsText(source, dest, filterChains, inputEncoding, 
                  outputEncoding, project);
    } else if (canUseFileChannels(source, dest)) {
        copyUsingFileChannels(source, dest);
    } else {
        copyAsBinary(source, dest, append, project);
    }
    
    if (preserveLastModified) {
        preserveLastModifiedTime(source, dest);
    }
}

private static boolean needsSpecialHandling(Resource dest, boolean force) 
        throws IOException {
    File destFile = getFileFromResource(dest);
    return destFile != null && destFile.isFile() && !destFile.canWrite();
}

private static void handleReadOnlyDestination(Resource dest, boolean force) 
        throws IOException {
    File destFile = getFileFromResource(dest);
    if (destFile != null && destFile.isFile() && !destFile.canWrite()) {
        if (!force) {
            throw new IOException("can't write to read-only destination "
                                  + "file " + destFile);
        } else if (!FILE_UTILS.tryHardToDelete(destFile)) {
            throw new IOException("failed to delete read-only "
                                  + "destination file " + destFile);
        }
    }
}

private static File getFileFromResource(Resource resource) {
    if (resource.as(FileProvider.class) != null) {
        return ((FileProvider) resource.as(FileProvider.class)).getFile();
    }
    return null;
}

private static boolean requiresTextProcessing(Vector filterChains, 
                                              String inputEncoding, 
                                              String outputEncoding) {
    return (filterChains != null && filterChains.size() > 0)
           || (inputEncoding != null && !inputEncoding.equals(outputEncoding))
           || (inputEncoding == null && outputEncoding != null);
}

private static boolean canUseFileChannels(Resource source, Resource dest) {
    File destFile = getFileFromResource(dest);
    return source.as(FileProvider.class) != null && destFile != null;
}

private static void copyWithFilterSets(Resource source, Resource dest,
                                     FilterSetCollection filters, Vector filterChains,
                                     String inputEncoding, String outputEncoding,
                                     Project project) throws IOException {
    BufferedReader in = null;
    BufferedWriter out = null;
    try {
        in = createBufferedReader(source, inputEncoding);
        out = createBufferedWriter(dest, outputEncoding, project, false);
        
        if (filterChains != null && filterChains.size() > 0) {
            in = applyFilterChains(in, filterChains, project);
        }
        
        processLinesWithFilters(in, out, filters);
    } finally {
        FileUtils.close(out);
        FileUtils.close(in);
    }
}

private static void copyAsText(Resource source, Resource dest,
                              Vector filterChains,
                              String inputEncoding, String outputEncoding,
                              Project project) throws IOException {
    BufferedReader in = null;
    BufferedWriter out = null;
    try {
        in = createBufferedReader(source, inputEncoding);
        out = createBufferedWriter(dest, outputEncoding, project, false);
        
        if (filterChains != null && filterChains.size() > 0) {
            in = applyFilterChains(in, filterChains, project);
        }
        
        copyCharacters(in, out);
    } finally {
        FileUtils.close(out);
        FileUtils.close(in);
    }
}

private static void copyUsingFileChannels(Resource source, Resource dest) 
        throws IOException {
    File sourceFile = ((FileProvider) source.as(FileProvider.class)).getFile();
    File destFile = ((FileProvider) dest.as(FileProvider.class)).getFile();

    File parent = destFile.getParentFile();
    if (parent != null && !parent.isDirectory()
        && !destFile.getParentFile().mkdirs()) {
        throw new IOException("failed to create the parent directory"
                              + " for " + destFile);
    }

    FileInputStream in = null;
    FileOutputStream out = null;
    FileChannel srcChannel = null;
    FileChannel destChannel = null;

    try {
        in = new FileInputStream(sourceFile);
        out = new FileOutputStream(destFile);
            
        srcChannel = in.getChannel();
        destChannel = out.getChannel();
        
        long position = 0;
        long count = srcChannel.size();
        while (position < count) {
            long chunk = Math.min(MAX_IO_CHUNK_SIZE, count - position);
            position +=
                destChannel.transferFrom(srcChannel, position, chunk);
        }
    } finally {
        FileUtils.close(srcChannel);
        FileUtils.close(destChannel);
        FileUtils.close(out);
        FileUtils.close(in);
    }
}

private static void copyAsBinary(Resource source, Resource dest, 
                               boolean append, Project project) 
        throws IOException {
    InputStream in = null;
    OutputStream out = null;
    try {
        in = source.getInputStream();
        out = getOutputStream(dest, append, project);

        byte[] buffer = new byte[FileUtils.BUF_SIZE];
        int count = 0;
        do {
            out.write(buffer, 0, count);
            count = in.read(buffer, 0, buffer.length);
        } while (count != -1);
    } finally {
        FileUtils.close(out);
        FileUtils.close(in);
    }
}

private static BufferedReader createBufferedReader(Resource source, 
                                                   String encoding) 
        throws IOException {
    InputStreamReader isr = null;
    if (encoding == null) {
        isr = new InputStreamReader(source.getInputStream());
    } else {
        isr = new InputStreamReader(source.getInputStream(), encoding);
    }
    return new BufferedReader(isr);
}

private static BufferedWriter createBufferedWriter(Resource dest, 
                                                  String encoding, 
                                                  Project project, 
                                                  boolean append) 
        throws IOException {
    OutputStream os = getOutputStream(dest, append, project);
    OutputStreamWriter osw;
    if (encoding == null) {
        osw = new OutputStreamWriter(os);
    } else {
        osw = new OutputStreamWriter(os, encoding);
    }
    return new BufferedWriter(osw);
}

private static BufferedReader applyFilterChains(BufferedReader in, 
                                                Vector filterChains, 
                                                Project project) {
    ChainReaderHelper crh = new ChainReaderHelper();
    crh.setBufferSize(FileUtils.BUF_SIZE);
    crh.setPrimaryReader(in);
    crh.setFilterChains(filterChains);
    crh.setProject(project);
    Reader rdr = crh.getAssembledReader();
    return new BufferedReader(rdr);
}

private static void processLinesWithFilters(BufferedReader in, 
                                          BufferedWriter out, 
                                          FilterSetCollection filters) 
        throws IOException {
    LineTokenizer lineTokenizer = new LineTokenizer();
    lineTokenizer.setIncludeDelims(true);
    String newline = null;
    String line = lineTokenizer.getToken(in);
    while (line != null) {
        if (line.length() == 0) {
            out.newLine();
        } else {
            newline = filters.replaceTokens(line);
            out.write(newline);
        }
        line = lineTokenizer.getToken(in);
    }
}

private static void copyCharacters(BufferedReader in, BufferedWriter out) 
        throws IOException {
    char[] buffer = new char[FileUtils.BUF_SIZE];
    while (true) {
        int nRead = in.read(buffer, 0, buffer.length);
        if (nRead == -1) {
            break;
        }
        out.write(buffer, 0, nRead);
    }
}

private static void preserveLastModifiedTime(Resource source, Resource dest) {
    Touchable t = (Touchable) dest.as(Touchable.class);
    if (t != null) {
        setLastModified(t, source.getLastModified());
    }
}