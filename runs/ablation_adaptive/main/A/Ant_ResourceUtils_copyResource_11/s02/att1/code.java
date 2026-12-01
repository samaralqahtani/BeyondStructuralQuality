public static void copyResource(Resource source, Resource dest, FilterSetCollection filters, Vector filterChains,
                                boolean overwrite, boolean preserveLastModified, boolean append,
                                String inputEncoding, String outputEncoding, Project project, boolean force)
        throws IOException {
    if (!shouldCopy(overwrite, source, dest)) {
        return;
    }

    File destFile = getDestFile(dest);
    validateDestFile(destFile, force);

    if (areFilterSetsAvailable(filters)) {
        copyWithFilterSets(source, dest, filters, filterChains, append, inputEncoding, outputEncoding, project);
    } else if (shouldCopyWithFilterChainsOrEncodings(filterChains, inputEncoding, outputEncoding)) {
        copyWithFilterChainsOrEncodings(source, dest, filterChains, append, inputEncoding, outputEncoding, project);
    } else if (shouldCopyWithFileChannels(source, destFile)) {
        copyWithFileChannels(source, destFile);
    } else {
        copyWithStreams(source, dest, append, project);
    }

    if (preserveLastModified) {
        setLastModified(dest, source.getLastModified());
    }
}

private static boolean shouldCopy(boolean overwrite, Resource source, Resource dest) {
    return overwrite || SelectorUtils.isOutOfDate(source, dest, FileUtils.getFileUtils().getFileTimestampGranularity());
}

private static File getDestFile(Resource dest) {
    FileProvider fileProvider = dest.as(FileProvider.class);
    return fileProvider != null ? fileProvider.getFile() : null;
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

private static boolean areFilterSetsAvailable(FilterSetCollection filters) {
    return filters != null && filters.hasFilters();
}

private static boolean shouldCopyWithFilterChainsOrEncodings(Vector filterChains, String inputEncoding, String outputEncoding) {
    return areFilterChainsAvailable(filterChains) || !Objects.equals(inputEncoding, outputEncoding);
}

private static boolean areFilterChainsAvailable(Vector filterChains) {
    return filterChains != null && filterChains.size() > 0;
}

private static boolean shouldCopyWithFileChannels(Resource source, File destFile) {
    return source.as(FileProvider.class) != null && destFile != null;
}

private static void setLastModified(Resource dest, long lastModified) {
    Touchable t = dest.as(Touchable.class);
    if (t != null) {
        t.setLastModified(lastModified);
    }
}

// Implement the methods copyWithFilterSets, copyWithFilterChainsOrEncodings, copyWithFileChannels, and copyWithStreams
// Each of these methods should contain the corresponding code from the original method.