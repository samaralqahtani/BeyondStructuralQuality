public static void copyResource(Resource source, Resource dest,
                        FilterSetCollection filters, Vector filterChains,
                        boolean overwrite, boolean preserveLastModified,
                        boolean append,
                        String inputEncoding, String outputEncoding,
                        Project project, boolean force)
    throws IOException {
    if (!shouldCopy(source, dest, overwrite)) {
        return;
    }
    File destFile = getDestFile(dest);
    validateDestFile(destFile, force);
    if (isFilterSetsAvailable(filters)) {
        handleFilterSets(source, dest, filters, filterChains, append, inputEncoding, outputEncoding, project);
    } else if (isFilterChainsAvailable(filterChains, inputEncoding, outputEncoding)) {
        handleFilterChains(source, dest, filterChains, append, inputEncoding, outputEncoding, project);
    } else if (source.as(FileProvider.class) != null && destFile != null) {
        handleFileProvider(source, destFile);
    } else {
        handleElse(source, dest, append, project);
    }
    if (preserveLastModified) {
        setLastModified(dest, source.getLastModified());
    }
}

private static boolean shouldCopy(Resource source, Resource dest, boolean overwrite) {
    return overwrite || SelectorUtils.isOutOfDate(source, dest, FileUtils.getFileUtils().getFileTimestampGranularity());
}

private static File getDestFile(Resource dest) {
    File destFile = null;
    if (dest.as(FileProvider.class) != null) {
        destFile = ((FileProvider) dest.as(FileProvider.class)).getFile();
    }
    return destFile;
}

private static void validateDestFile(File destFile, boolean force) throws IOException {
    if (destFile != null && destFile.isFile() && !destFile.canWrite()) {
        if (!force) {
            throw new IOException("can't write to read-only destination file " + destFile);
        } else if (!FILE_UTILS.tryHardToDelete(destFile)) {
            throw new IOException("failed to delete read-only destination file " + destFile);
        }
    }
}

private static boolean isFilterSetsAvailable(FilterSetCollection filters) {
    return filters != null && filters.hasFilters();
}

private static boolean isFilterChainsAvailable(Vector filterChains, String inputEncoding, String outputEncoding) {
    return filterChains != null && filterChains.size() > 0 || (inputEncoding != null && !inputEncoding.equals(outputEncoding)) || (inputEncoding == null && outputEncoding != null);
}

private static void handleFilterSets(Resource source, Resource dest, FilterSetCollection filters, Vector filterChains, boolean append, String inputEncoding, String outputEncoding, Project project) throws IOException {
    BufferedReader in = null;
    BufferedWriter out = null;
    try {
        in = getBufferedReader(source, inputEncoding);
        out = getBufferedWriter(dest, append, outputEncoding, project);
        if (filterChains != null && filterChains.size() > 0) {
            in = getChainReaderHelper(in, filterChains, project);
        }
        processLines(in, out, filters);
    } finally {
        FileUtils.close(out);
        FileUtils.close(in);
    }
}

private static BufferedReader getBufferedReader(Resource source, String inputEncoding) throws IOException {
    InputStreamReader isr = inputEncoding == null ? new InputStreamReader(source.getInputStream()) : new InputStreamReader(source.getInputStream(), inputEncoding);
    return new BufferedReader(isr);
}

private static BufferedWriter getBufferedWriter(Resource dest, boolean append, String outputEncoding, Project project) throws IOException {
    OutputStream os = getOutputStream(dest, append, project);
    OutputStreamWriter osw = outputEncoding == null ? new OutputStreamWriter(os) : new OutputStreamWriter(os, outputEncoding);
    return new BufferedWriter(osw);
}

private static BufferedReader getChainReaderHelper(BufferedReader in, Vector filterChains, Project project) {
    ChainReaderHelper crh = new ChainReaderHelper();
    crh.setBufferSize(FileUtils.BUF_SIZE);
    crh.setPrimaryReader(in);
    crh.setFilterChains(filterChains);
    crh.setProject(project);
    Reader rdr = crh.getAssembledReader();
    return new BufferedReader(rdr);
}

private static void processLines(BufferedReader in, BufferedWriter out, FilterSetCollection filters) throws IOException {
    LineTokenizer lineTokenizer = new LineTokenizer();
    lineTokenizer.setIncludeDelims(true);
    String newline;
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

private static void handleFilterChains(Resource source, Resource dest, Vector filterChains, boolean append, String inputEncoding, String outputEncoding, Project project) throws IOException {
    BufferedReader in = null;
    BufferedWriter out = null;
    try {
        in = getBufferedReader(source, inputEncoding);
        out = getBufferedWriter(dest, append, outputEncoding, project);
        if (filterChains != null && filterChains.size() > 0) {
            in = getChainReaderHelper(in, filterChains, project);
        }
        copyChars(in, out);
    } finally {
        FileUtils.close(out);
        FileUtils.close(in);
    }
}

private static void copyChars(BufferedReader in, BufferedWriter out) throws IOException {
    char[] buffer = new char[FileUtils.BUF_SIZE];
    int nRead;
    while ((nRead = in.read(buffer, 0, buffer.length)) != -1) {
        out.write(buffer, 0, nRead);
    }
}

private static void handleFileProvider(Resource source, File destFile) throws IOException {
    File sourceFile = ((FileProvider) source.as(FileProvider.class)).getFile();
    createParentDirectory(destFile);
    FileInputStream in = null;
    FileOutputStream out = null;
    FileChannel srcChannel = null;
    FileChannel destChannel = null;
    try {
        in = new FileInputStream(sourceFile);
        out = new FileOutputStream(destFile);
        srcChannel = in.getChannel();
        destChannel = out.getChannel();
        copyFileChannel(srcChannel, destChannel);
    } finally {
        FileUtils.close(srcChannel);
        FileUtils.close(destChannel);
        FileUtils.close(out);
        FileUtils.close(in);
    }
}

private static void createParentDirectory(File destFile) throws IOException {
    File parent = destFile.getParentFile();
    if (parent != null && !parent.isDirectory() && !destFile.getParentFile().mkdirs()) {
        throw new IOException("failed to create the parent directory for " + destFile);
    }
}

private static void copyFileChannel(FileChannel srcChannel, FileChannel destChannel) throws IOException {
    long position = 0;
    long count = srcChannel.size();
    while (position < count) {
        long chunk = Math.min(MAX_IO_CHUNK_SIZE, count - position);
        position += destChannel.transferFrom(srcChannel, position, chunk);
    }
}

private static void handleElse(Resource source, Resource dest, boolean append, Project project) throws IOException {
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

private static void copyBytes(InputStream in, OutputStream out) throws IOException {
    byte[] buffer = new byte[FileUtils.BUF_SIZE];
    int count;
    while ((count = in.read(buffer, 0, buffer.length)) != -1) {
        out.write(buffer, 0, count);
    }
}

private static void setLastModified(Resource dest, long lastModified) {
    Touchable t = (Touchable) dest.as(Touchable.class);
    if (t != null) {
        t.setLastModified(lastModified);
    }
}