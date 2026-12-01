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

    if (!shouldCopy(source, dest, overwrite)) {
        return;
    }

    boolean hasFilterSets = filters != null && filters.hasFilters();
    boolean hasFilterChains = filterChains != null && !filterChains.isEmpty();

    FileProvider destProvider =
        (FileProvider) dest.as(FileProvider.class);
    File destFile = destProvider == null ? null : destProvider.getFile();

    prepareDestination(destFile, force);

    if (hasFilterSets) {
        copyWithFilterSets(source, dest, filters, filterChains,
                           hasFilterChains, append, inputEncoding,
                           outputEncoding, project);
    } else if (requiresTextCopy(hasFilterChains, inputEncoding,
                                outputEncoding)) {
        copyText(source, dest, filterChains, hasFilterChains, append,
                 inputEncoding, outputEncoding, project);
    } else {
        FileProvider sourceProvider =
            (FileProvider) source.as(FileProvider.class);

        if (sourceProvider != null && destFile != null) {
            copyFile(sourceProvider.getFile(), destFile);
        } else {
            copyBinary(source, dest, append, project);
        }
    }

    preserveLastModified(source, dest, preserveLastModified);
}

private static boolean shouldCopy(Resource source, Resource dest,
                                  boolean overwrite) {
    return overwrite
        || SelectorUtils.isOutOfDate(
            source, dest,
            FileUtils.getFileUtils().getFileTimestampGranularity());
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

private static void copyWithFilterSets(Resource source, Resource dest,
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
        in = applyFilterChains(in, filterChains, hasFilterChains, project);

        LineTokenizer tokenizer = new LineTokenizer();
        tokenizer.setIncludeDelims(true);

        String line;
        while ((line = tokenizer.getToken(in)) != null) {
            if (line.length() == 0) {
                out.newLine();
            } else {
                out.write(filters.replaceTokens(line));
            }
        }
    } finally {
        FileUtils.close(out);
        FileUtils.close(in);
    }
}

private static void copyText(Resource source, Resource dest,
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
        in = applyFilterChains(in, filterChains, hasFilterChains, project);

        char[] buffer = new char[FileUtils.BUF_SIZE];
        int count;
        while ((count = in.read(buffer, 0, buffer.length)) != -1) {
            out.write(buffer, 0, count);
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
    } catch (RuntimeException ex) {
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
    } catch (RuntimeException ex) {
        FileUtils.close(output);
        throw ex;
    }
}

private static BufferedReader applyFilterChains(BufferedReader reader,
                                                Vector filterChains,
                                                boolean hasFilterChains,
                                                Project project) {
    if (!hasFilterChains) {
        return reader;
    }

    ChainReaderHelper helper = new ChainReaderHelper();
    helper.setBufferSize(FileUtils.BUF_SIZE);
    helper.setPrimaryReader(reader);
    helper.setFilterChains(filterChains);
    helper.setProject(project);

    Reader assembledReader = helper.getAssembledReader();
    return new BufferedReader(assembledReader);
}

private static void copyFile(File sourceFile, File destFile)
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

        long position = 0;
        long size = sourceChannel.size();

        while (position < size) {
            long chunk = Math.min(MAX_IO_CHUNK_SIZE, size - position);
            long transferred =
                destChannel.transferFrom(sourceChannel, position, chunk);

            if (transferred <= 0) {
                break;
            }
            position += transferred;
        }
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

private static void copyBinary(Resource source, Resource dest,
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