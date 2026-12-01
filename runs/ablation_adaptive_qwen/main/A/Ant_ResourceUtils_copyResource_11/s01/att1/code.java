public static void copyResource(Resource source, Resource dest,
                        FilterSetCollection filters, Vector filterChains,
                        boolean overwrite, boolean preserveLastModified,
                                boolean append,
                                String inputEncoding, String outputEncoding,
                                Project project, boolean force)
    throws IOException {
    if (!shouldCopyResource(source, dest, overwrite)) {
        return;
    }
    
    validateAndPrepareDestination(dest, force);
    
    final boolean filterSetsAvailable = hasFilterSets(filters);
    final boolean filterChainsAvailable = hasFilterChains(filterChains);
    
    if (filterSetsAvailable) {
        copyWithFilterSets(source, dest, filters, filterChains, append, 
                          inputEncoding, outputEncoding, project);
    } else if (requiresTextProcessing(filterChainsAvailable, inputEncoding, outputEncoding)) {
        copyWithTextProcessing(source, dest, filterChains, append,
                               inputEncoding, outputEncoding, project);
    } else if (canUseFileChannels(source, dest)) {
        copyWithFileChannels(source, dest, append, project);
    } else {
        copyRawBytes(source, dest, append, project);
    }
    
    if (preserveLastModified) {
        preserveLastModifiedTime(source, dest);
    }
}

private static boolean shouldCopyResource(Resource source, Resource dest, boolean overwrite) 
        throws IOException {
    return overwrite || SelectorUtils.isOutOfDate(source, dest, 
            FileUtils.getFileUtils().getFileTimestampGranularity());
}

private static void validateAndPrepareDestination(Resource dest, boolean force) 
        throws IOException {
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

private static boolean hasFilterSets(FilterSetCollection filters) {
    return filters != null && filters.hasFilters();
}

private static boolean hasFilterChains(Vector filterChains) {
    return filterChains != null && filterChains.size() > 0;
}

private static boolean requiresTextProcessing(boolean filterChainsAvailable, 
                                              String inputEncoding, String outputEncoding) {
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
        
        if (hasFilterChains(filterChains)) {
            in = applyFilterChains(in, filterChains, project);
        }
        
        copyLinesWithFiltering(in, out, filters);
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
        
        if (hasFilterChains(filterChains)) {
            in = applyFilterChains(in, filterChains, project);
        }
        
        copyCharacters(in, out);
    } finally {
        FileUtils.close(out);
        FileUtils.close(in);
    }
}

private static void copyWithFileChannels(Resource source, Resource dest, 
                                       boolean append, Project project) 
        throws IOException {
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
        
        transferFileContent(srcChannel, destChannel);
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
        copyBytes(in, out);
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

private static BufferedReader applyFilterChains(BufferedReader reader, 
                                              Vector filterChains, Project project) {
    ChainReaderHelper crh = new ChainReaderHelper();
    crh.setBufferSize(FileUtils.BUF_SIZE);
    crh.setPrimaryReader(reader);
    crh.setFilterChains(filterChains);
    crh.setProject(project);
    Reader filteredReader = crh.getAssembledReader();
    return new BufferedReader(filteredReader);
}

private static void copyLinesWithFiltering(BufferedReader in, BufferedWriter out,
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

private static void transferFileContent(FileChannel srcChannel, FileChannel destChannel) 
        throws IOException {
    long position = 0;
    long count = srcChannel.size();
    while (position < count) {
        long chunk = Math.min(MAX_IO_CHUNK_SIZE, count - position);
        position += destChannel.transferFrom(srcChannel, position, chunk);
    }
}

private static void copyBytes(InputStream in, OutputStream out) throws IOException {
    byte[] buffer = new byte[FileUtils.BUF_SIZE];
    int count = 0;
    do {
        out.write(buffer, 0, count);
        count = in.read(buffer, 0, buffer.length);
    } while (count != -1);
}

private static void preserveLastModifiedTime(Resource source, Resource dest) 
        throws IOException {
    Touchable touchable = dest.as(Touchable.class);
    if (touchable != null) {
        setLastModified(touchable, source.getLastModified());
    }
}