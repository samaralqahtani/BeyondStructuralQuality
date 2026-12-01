public static void copyResource(Resource source, Resource dest, FilterSetCollection filters, Vector filterChains,
                                boolean overwrite, boolean preserveLastModified, boolean append, String inputEncoding,
                                String outputEncoding, Project project, boolean force) throws IOException {
    if (!shouldCopy(overwrite, source, dest)) {
        return;
    }

    File destFile = getDestinationFile(dest);
    validateDestinationFile(destFile, force);

    boolean filterSetsAvailable = filters != null && filters.hasFilters();
    boolean filterChainsAvailable = filterChains != null && !filterChains.isEmpty();

    if (filterSetsAvailable) {
        copyWithFilters(source, dest, filters, filterChains, append, inputEncoding, outputEncoding, project, filterChainsAvailable);
    } else if (requiresEncodingOrFilterChains(filterChainsAvailable, inputEncoding, outputEncoding)) {
        copyWithEncoding(source, dest, filterChains, append, inputEncoding, outputEncoding, project, filterChainsAvailable);
    } else if (isFileToFileCopy(source, destFile)) {
        copyFileToFile(source, destFile);
    } else {
        copyStreamToStream(source, dest, append, project);
    }

    if (preserveLastModified) {
        preserveLastModified(dest, source);
    }
}

private static boolean shouldCopy(boolean overwrite, Resource source, Resource dest) {
    return overwrite || SelectorUtils.isOutOfDate(source, dest, FileUtils.getFileUtils().getFileTimestampGranularity());
}

private static File getDestinationFile(Resource dest) {
    FileProvider fileProvider = dest.as(FileProvider.class);
    return fileProvider != null ? fileProvider.getFile() : null;
}

private static void validateDestinationFile(File destFile, boolean force) throws IOException {
    if (destFile != null && destFile.isFile() && !destFile.canWrite()) {
        if (!force) {
            throw new IOException("Can't write to read-only destination file " + destFile);
        } else if (!FileUtils.getFileUtils().tryHardToDelete(destFile)) {
            throw new IOException("Failed to delete read-only destination file " + destFile);
        }
    }
}

private static boolean requiresEncodingOrFilterChains(boolean filterChainsAvailable, String inputEncoding, String outputEncoding) {
    return filterChainsAvailable || (inputEncoding != null && !inputEncoding.equals(outputEncoding)) || (inputEncoding == null && outputEncoding != null);
}

private static boolean isFileToFileCopy(Resource source, File destFile) {
    return source.as(FileProvider.class) != null && destFile != null;
}

private static void copyWithFilters(Resource source, Resource dest, FilterSetCollection filters, Vector filterChains,
                                    boolean append, String inputEncoding, String outputEncoding, Project project,
                                    boolean filterChainsAvailable) throws IOException {
    try (BufferedReader in = createBufferedReader(source, inputEncoding, filterChains, project, filterChainsAvailable);
         BufferedWriter out = createBufferedWriter(dest, append, outputEncoding, project)) {
        LineTokenizer lineTokenizer = new LineTokenizer();
        lineTokenizer.setIncludeDelims(true);
        String line;
        while ((line = lineTokenizer.getToken(in)) != null) {
            out.write(line.isEmpty() ? System.lineSeparator() : filters.replaceTokens(line));
        }
    }
}

private static void copyWithEncoding(Resource source, Resource dest, Vector filterChains, boolean append,
                                     String inputEncoding, String outputEncoding, Project project,
                                     boolean filterChainsAvailable) throws IOException {
    try (BufferedReader in = createBufferedReader(source, inputEncoding, filterChains, project, filterChainsAvailable);
         BufferedWriter out = createBufferedWriter(dest, append, outputEncoding, project)) {
        char[] buffer = new char[FileUtils.BUF_SIZE];
        int nRead;
        while ((nRead = in.read(buffer)) != -1) {
            out.write(buffer, 0, nRead);
        }
    }
}

private static void copyFileToFile(Resource source, File destFile) throws IOException {
    File sourceFile = ((FileProvider) source.as(FileProvider.class)).getFile();
    File parent = destFile.getParentFile();
    if (parent != null && !parent.isDirectory() && !parent.mkdirs()) {
        throw new IOException("Failed to create the parent directory for " + destFile);
    }

    try (FileInputStream in = new FileInputStream(sourceFile);
         FileOutputStream out = new FileOutputStream(destFile);
         FileChannel srcChannel = in.getChannel();
         FileChannel destChannel = out.getChannel()) {
        long position = 0;
        long count = srcChannel.size();
        while (position < count) {
            long chunk = Math.min(FileUtils.MAX_IO_CHUNK_SIZE, count - position);
            position += destChannel.transferFrom(srcChannel, position, chunk);
        }
    }
}

private static void copyStreamToStream(Resource source, Resource dest, boolean append, Project project) throws IOException {
    try (InputStream in = source.getInputStream();
         OutputStream out = getOutputStream(dest, append, project)) {
        byte[] buffer = new byte[FileUtils.BUF_SIZE];
        int count;
        while ((count = in.read(buffer)) != -1) {
            out.write(buffer, 0, count);
        }
    }
}

private static BufferedReader createBufferedReader(Resource source, String inputEncoding, Vector filterChains,
                                                   Project project, boolean filterChainsAvailable) throws IOException {
    InputStreamReader isr = inputEncoding == null
            ? new InputStreamReader(source.getInputStream())
            : new InputStreamReader(source.getInputStream(), inputEncoding);
    BufferedReader reader = new BufferedReader(isr);

    if (filterChainsAvailable) {
        ChainReaderHelper crh = new ChainReaderHelper();
        crh.setBufferSize(FileUtils.BUF_SIZE);
        crh.setPrimaryReader(reader);
        crh.setFilterChains(filterChains);
        crh.setProject(project);
        reader = new BufferedReader(crh.getAssembledReader());
    }

    return reader;
}

private static BufferedWriter createBufferedWriter(Resource dest, boolean append, String outputEncoding, Project project) throws IOException {
    OutputStream os = getOutputStream(dest, append, project);
    OutputStreamWriter osw = outputEncoding == null ? new OutputStreamWriter(os) : new OutputStreamWriter(os, outputEncoding);
    return new BufferedWriter(osw);
}

private static void preserveLastModified(Resource dest, Resource source) {
    Touchable t = dest.as(Touchable.class);
    if (t != null) {
        t.touch(source.getLastModified());
    }
}