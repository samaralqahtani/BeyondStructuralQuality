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
    
    validateAndPrepareDestination(dest, force);
    
    final boolean filterSetsAvailable = (filters != null && filters.hasFilters());
    final boolean filterChainsAvailable = (filterChains != null && filterChains.size() > 0);

    if (filterSetsAvailable) {
        copyWithFilterSets(source, dest, filters, filterChains, append, 
                          inputEncoding, outputEncoding, project);
    } else if (requiresTextProcessing(filterChainsAvailable, inputEncoding, outputEncoding)) {
        copyWithTextProcessing(source, dest, filterChains, append, 
                              inputEncoding, outputEncoding, project);
    } else if (canUseFileChannels(source, dest)) {
        copyWithFileChannels(source, dest);
    } else {
        copyRawBytes(source, dest, append, project);
    }
    
    if (preserveLastModified) {
        preserveLastModifiedTimestamp(source, dest);
    }
}

private static void validateAndPrepareDestination(Resource dest, boolean force) throws IOException {
    File destFile = getFileFromResource(dest);
    if (destFile != null && destFile.isFile() && !destFile.canWrite()) {
        if (!force) {
            throw new IOException("can't write to read-only destination file " + destFile);
        } else if (!FILE_UTILS.tryHardToDelete(destFile)) {
            throw new IOException("failed to delete read-only destination file " + destFile);
        }
    }
}

private static File getFileFromResource(Resource resource) {
    FileProvider provider = resource.as(FileProvider.class);
    return provider != null ? provider.getFile() : null;
}

private static boolean requiresTextProcessing(boolean filterChainsAvailable, 
                                            String inputEncoding, 
                                            String outputEncoding) {
    return filterChainsAvailable || 
           (inputEncoding != null && !inputEncoding.equals(outputEncoding)) ||
           (inputEncoding == null && outputEncoding != null);
}

private static boolean canUseFileChannels(Resource source, Resource dest) {
    File sourceFile = getFileFromResource(source);
    File destFile = getFileFromResource(dest);
    return sourceFile != null && destFile != null;
}

private static void copyWithFilterSets(Resource source, Resource dest,
                                     FilterSetCollection filters, Vector filterChains,
                                     boolean append, String inputEncoding, 
                                     String outputEncoding, Project project) 
        throws IOException {
    BufferedReader in = null;
    BufferedWriter out = null;
    try {
        in = createBufferedReader(source, inputEncoding);
        out = createBufferedWriter(dest, append, outputEncoding, project);
        
        if (!filterChains.isEmpty()) {
            in = applyFilterChains(in, filterChains, project);
        }
        
        processLines(in, out, filters);
    } finally {
        FileUtils.close(out);
        FileUtils.close(in);
    }
}

private static void copyWithTextProcessing(Resource source, Resource dest,
                                         Vector filterChains, boolean append,
                                         String inputEncoding, String outputEncoding, 
                                         Project project) 
        throws IOException {
    BufferedReader in = null;
    BufferedWriter out = null;
    try {
        in = createBufferedReader(source, inputEncoding);
        out = createBufferedWriter(dest, append, outputEncoding, project);
        
        if (!filterChains.isEmpty()) {
            in = applyFilterChains(in, filterChains, project);
        }
        
        copyCharacters(in, out);
    } finally {
        FileUtils.close(out);
        FileUtils.close(in);
    }
}

private static void copyWithFileChannels(Resource source, Resource dest) throws IOException {
    File sourceFile = getFileFromResource(source);
    File destFile = getFileFromResource(dest);
    
    prepareDestinationDirectory(destFile);
    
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
            position += destChannel.transferFrom(srcChannel, position, chunk);
        }
    } finally {
        FileUtils.close(srcChannel);
        FileUtils.close(destChannel);
        FileUtils.close(out);
        FileUtils.close(in);
    }
}

private static void copyRawBytes(Resource source, Resource dest, 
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

private static BufferedReader createBufferedReader(Resource source, String encoding) 
        throws IOException {
    InputStreamReader isr = (encoding == null) ?
        new InputStreamReader(source.getInputStream()) :
        new InputStreamReader(source.getInputStream(), encoding);
    return new BufferedReader(isr);
}

private static BufferedWriter createBufferedWriter(Resource dest, boolean append,
                                                 String encoding, Project project) 
        throws IOException {
    OutputStream os = getOutputStream(dest, append, project);
    OutputStreamWriter osw = (encoding == null) ?
        new OutputStreamWriter(os) :
        new OutputStreamWriter(os, encoding);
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

private static void processLines(BufferedReader in, BufferedWriter out, 
                               FilterSetCollection filters) 
        throws IOException {
    LineTokenizer lineTokenizer = new LineTokenizer();
    lineTokenizer.setIncludeDelims(true);
    String line = lineTokenizer.getToken(in);
    while (line != null) {
        if (line.length() == 0) {
            out.newLine();
        } else {
            String newline = filters.replaceTokens(line);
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

private static void prepareDestinationDirectory(File destFile) throws IOException {
    File parent = destFile.getParentFile();
    if (parent != null && !parent.isDirectory() && !destFile.getParentFile().mkdirs()) {
        throw new IOException("failed to create the parent directory for " + destFile);
    }
}

private static void preserveLastModifiedTimestamp(Resource source, Resource dest) 
        throws IOException {
    Touchable t = dest.as(Touchable.class);
    if (t != null) {
        setLastModified(t, source.getLastModified());
    }
}