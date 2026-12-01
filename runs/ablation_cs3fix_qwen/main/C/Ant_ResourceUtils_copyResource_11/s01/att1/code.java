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

    if (needsFilePermissionCheck(dest, force)) {
        handleFilePermissions(dest, force);
    }

    if (filterSetsAvailable) {
        copyWithFilterSets(source, dest, filters, filterChains, append, 
                          inputEncoding, outputEncoding, project);
    } else if (filterChainsAvailable || needsEncodingHandling(inputEncoding, outputEncoding)) {
        copyWithFilteringOrEncoding(source, dest, filterChains, append, 
                                   inputEncoding, outputEncoding, project);
    } else if (canUseFileChannels(source, dest)) {
        copyUsingFileChannels(source, dest);
    } else {
        copyRawBytes(source, dest, append, project);
    }
    
    if (preserveLastModified) {
        preserveLastModifiedTime(source, dest);
    }
}

private static boolean needsFilePermissionCheck(Resource dest, boolean force) throws IOException {
    File destFile = getFileFromResource(dest);
    return destFile != null && destFile.isFile() && !destFile.canWrite();
}

private static void handleFilePermissions(Resource dest, boolean force) throws IOException {
    File destFile = getFileFromResource(dest);
    if (destFile == null) return;
    
    if (!force) {
        throw new IOException("can't write to read-only destination file " + destFile);
    } else if (!FILE_UTILS.tryHardToDelete(destFile)) {
        throw new IOException("failed to delete read-only destination file " + destFile);
    }
}

private static File getFileFromResource(Resource resource) throws IOException {
    if (resource.as(FileProvider.class) != null) {
        return ((FileProvider) resource.as(FileProvider.class)).getFile();
    }
    return null;
}

private static boolean needsEncodingHandling(String inputEncoding, String outputEncoding) {
    return (inputEncoding != null && !inputEncoding.equals(outputEncoding)) ||
           (inputEncoding == null && outputEncoding != null);
}

private static boolean canUseFileChannels(Resource source, Resource dest) throws IOException {
    File destFile = getFileFromResource(dest);
    return source.as(FileProvider.class) != null && destFile != null;
}

private static void copyWithFilterSets(Resource source, Resource dest,
                                     FilterSetCollection filters, Vector filterChains,
                                     boolean append, String inputEncoding, 
                                     String outputEncoding, Project project) throws IOException {
    BufferedReader in = null;
    BufferedWriter out = null;
    try {
        in = createBufferedReader(source, inputEncoding);
        out = createBufferedWriter(dest, outputEncoding, append, project);
        
        if (filterChains != null && filterChains.size() > 0) {
            in = createFilteredReader(in, filterChains, project);
        }
        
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
    } finally {
        FileUtils.close(out);
        FileUtils.close(in);
    }
}

private static void copyWithFilteringOrEncoding(Resource source, Resource dest,
                                              Vector filterChains, boolean append,
                                              String inputEncoding, String outputEncoding,
                                              Project project) throws IOException {
    BufferedReader in = null;
    BufferedWriter out = null;
    try {
        in = createBufferedReader(source, inputEncoding);
        out = createBufferedWriter(dest, outputEncoding, append, project);
        
        if (filterChains != null && filterChains.size() > 0) {
            in = createFilteredReader(in, filterChains, project);
        }
        
        char[] buffer = new char[FileUtils.BUF_SIZE];
        while (true) {
            int nRead = in.read(buffer, 0, buffer.length);
            if (nRead == -1) {
                break;
            }
            out.write(buffer, 0, nRead);
        }
    } finally {
        FileUtils.close(out);
        FileUtils.close(in);
    }
}

private static BufferedReader createBufferedReader(Resource source, String encoding) throws IOException {
    InputStreamReader isr = (encoding == null) ?
        new InputStreamReader(source.getInputStream()) :
        new InputStreamReader(source.getInputStream(), encoding);
    return new BufferedReader(isr);
}

private static BufferedWriter createBufferedWriter(Resource dest, String encoding, 
                                                 boolean append, Project project) throws IOException {
    OutputStream os = getOutputStream(dest, append, project);
    OutputStreamWriter osw = (encoding == null) ?
        new OutputStreamWriter(os) :
        new OutputStreamWriter(os, encoding);
    return new BufferedWriter(osw);
}

private static BufferedReader createFilteredReader(BufferedReader primaryReader,
                                                Vector filterChains, Project project) {
    ChainReaderHelper crh = new ChainReaderHelper();
    crh.setBufferSize(FileUtils.BUF_SIZE);
    crh.setPrimaryReader(primaryReader);
    crh.setFilterChains(filterChains);
    crh.setProject(project);
    Reader rdr = crh.getAssembledReader();
    return new BufferedReader(rdr);
}

private static void copyUsingFileChannels(Resource source, Resource dest) throws IOException {
    File sourceFile = ((FileProvider) source.as(FileProvider.class)).getFile();
    File destFile = ((FileProvider) dest.as(FileProvider.class)).getFile();

    File parent = destFile.getParentFile();
    if (parent != null && !parent.isDirectory() && !destFile.getParentFile().mkdirs()) {
        throw new IOException("failed to create the parent directory for " + destFile);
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
                               boolean append, Project project) throws IOException {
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

private static void preserveLastModifiedTime(Resource source, Resource dest) throws IOException {
    Touchable t = (Touchable) dest.as(Touchable.class);
    if (t != null) {
        setLastModified(t, source.getLastModified());
    }
}