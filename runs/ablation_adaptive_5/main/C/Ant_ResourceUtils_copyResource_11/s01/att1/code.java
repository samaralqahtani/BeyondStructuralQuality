public static void copyResource(Resource source, Resource dest,
                                FilterSetCollection filters,
                                Vector filterChains,
                                boolean overwrite,
                                boolean preserveLastModified,
                                boolean append,
                                String inputEncoding,
                                String outputEncoding,
                                Project project,
                                boolean force)
    throws IOException {

    if (!overwrite
        && !SelectorUtils.isOutOfDate(
            source, dest,
            FileUtils.getFileUtils().getFileTimestampGranularity())) {
        return;
    }

    boolean hasFilters = filters != null && filters.hasFilters();
    boolean hasFilterChains = filterChains != null
        && filterChains.size() > 0;
    File destFile = getFile(dest);

    prepareDestination(destFile, force);

    if (hasFilters || requiresTextCopy(
            hasFilterChains, inputEncoding, outputEncoding)) {
        copyTextResource(source, dest, filters, filterChains,
                         hasFilterChains, append, inputEncoding,
                         outputEncoding, project);
    } else {
        File sourceFile = getFile(source);
        if (sourceFile != null && destFile != null) {
            copyFileResource(sourceFile, destFile);
        } else {
            copyBinaryResource(source, dest, append, project);
        }
    }

    preserveLastModified(source, dest, preserveLastModified);
}

private static File getFile(Resource resource) {
    FileProvider provider =
        (FileProvider) resource.as(FileProvider.class);
    return provider == null ? null : provider.getFile();
}

private static void prepareDestination(File destFile, boolean force)
    throws IOException {

    if (destFile == null || !destFile.isFile() || destFile.canWrite()) {
        return;
    }

    if (!force) {
        throw new IOException("can't write to read-only destination file "
                              + destFile);
    }

    if (!FILE_UTILS.tryHardToDelete(destFile)) {
        throw new IOException("failed to delete read-only destination file "
                              + destFile);
    }
}

private static boolean requiresTextCopy(boolean hasFilterChains,
                                        String inputEncoding,
                                        String outputEncoding) {
    if (hasFilterChains) {
        return true;
    }
    if (inputEncoding == null) {
        return outputEncoding != null;
    }
    return !inputEncoding.equals(outputEncoding);
}

private static void copyTextResource(Resource source, Resource dest,
                                     FilterSetCollection filters,
                                     Vector filterChains,
                                     boolean hasFilterChains,
                                     boolean append,
                                     String inputEncoding,
                                     String outputEncoding,
                                     Project project)
    throws IOException {

    BufferedReader in = null;
    BufferedWriter out = null;
    try {
        in = createReader(source, inputEncoding);
        out = createWriter(dest, append, outputEncoding, project);

        if (hasFilterChains) {
            in = createFilterChainReader(in, filterChains, project);
        }

        if (filters != null && filters.hasFilters()) {
            copyFilteredText(in, out, filters);
        } else {
            copyText(in, out);
        }
    } finally {
        FileUtils.close(out);
        FileUtils.close(in);
    }
}

private static BufferedReader createReader(Resource source, String encoding)
    throws IOException {

    InputStream input = source.getInputStream();
    try {
        InputStreamReader reader = encoding == null
            ? new InputStreamReader(input)
            : new InputStreamReader(input, encoding);
        return new BufferedReader(reader);
    } catch (IOException ex) {
        FileUtils.close(input);
        throw ex;
    }
}

private static BufferedWriter createWriter(Resource dest, boolean append,
                                           String encoding, Project project)
    throws IOException {

    OutputStream output = getOutputStream(dest, append, project);
    try {
        OutputStreamWriter writer = encoding == null
            ? new OutputStreamWriter(output)
            : new OutputStreamWriter(output, encoding);
        return new BufferedWriter(writer);
    } catch (IOException ex) {
        FileUtils.close(output);
        throw ex;
    }
}

private static BufferedReader createFilterChainReader(BufferedReader reader,
                                                       Vector filterChains,
                                                       Project project) {
    ChainReaderHelper helper = new ChainReaderHelper();
    helper.setBufferSize(FileUtils.BUF_SIZE);
    helper.setPrimaryReader(reader);
    helper.setFilterChains(filterChains);
    helper.setProject(project);
    return new BufferedReader(helper.getAssembledReader());
}

private static void copyFilteredText(BufferedReader in, BufferedWriter out,
                                     FilterSetCollection filters)
    throws IOException {

    LineTokenizer tokenizer = new LineTokenizer();
    tokenizer.setIncludeDelims(true);

    String line = tokenizer.getToken(in);
    while (line != null) {
        if (line.length() == 0) {
            out.newLine();
        } else {
            out.write(filters.replaceTokens(line));
        }
        line = tokenizer.getToken(in);
    }
}

private static void copyText(BufferedReader in, BufferedWriter out)
    throws IOException {

    char[] buffer = new char[FileUtils.BUF_SIZE];
    int count;
    while ((count = in.read(buffer, 0, buffer.length)) != -1) {
        out.write(buffer, 0, count);
    }
}

private static void copyFileResource(File sourceFile, File destFile)
    throws IOException {

    createParentDirectory(destFile);

    FileInputStream in = null;
    FileOutputStream out = null;
    FileChannel sourceChannel = null;
    FileChannel destChannel = null;

    try {
        in = new FileInputStream(sourceFile);
        out = new FileOutputStream(destFile);
        sourceChannel = in.getChannel();
        destChannel = out.getChannel();

        transfer(sourceChannel, destChannel);
    } finally {
        FileUtils.close(sourceChannel);
        FileUtils.close(destChannel);
        FileUtils.close(out);
        FileUtils.close(in);
    }
}

private static void createParentDirectory(File destFile) throws IOException {
    File parent = destFile.getParentFile();
    if (parent != null && !parent.isDirectory() && !parent.mkdirs()) {
        throw new IOException("failed to create the parent directory for "
                              + destFile);
    }
}

private static void transfer(FileChannel source, FileChannel dest)
    throws IOException {

    long position = 0;
    long size = source.size();

    while (position < size) {
        long chunk = Math.min(MAX_IO_CHUNK_SIZE, size - position);
        position += dest.transferFrom(source, position, chunk);
    }
}

private static void copyBinaryResource(Resource source, Resource dest,
                                       boolean append, Project project)
    throws IOException {

    InputStream in = null;
    OutputStream out = null;
    try {
        in = source.getInputStream();
        out = getOutputStream(dest, append, project);

        byte[] buffer = new byte[FileUtils.BUF_SIZE];
        int count;
        while ((count = in.read(buffer, 0, buffer.length)) != -1) {
            out.write(buffer, 0, count);
        }
    } finally {
        FileUtils.close(out);
        FileUtils.close(in);
    }
}

private static void preserveLastModified(Resource source, Resource dest,
                                         boolean preserve) {
    if (!preserve) {
        return;
    }

    Touchable touchable = (Touchable) dest.as(Touchable.class);
    if (touchable != null) {
        setLastModified(touchable, source.getLastModified());
    }
}