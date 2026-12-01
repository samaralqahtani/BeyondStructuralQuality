protected final void addResources(FileSet fileset, Resource[] resources, ZipOutputStream zOut) throws IOException {
    ArchiveFileSet archiveFileSet = extractArchiveFileSet(fileset);
    String prefix = getPrefix(archiveFileSet);
    String fullpath = getFullpath(archiveFileSet);
    int dirMode = getDirMode(archiveFileSet);
    int fileMode = getFileMode(archiveFileSet);

    validateAttributes(prefix, fullpath, resources);

    if (!prefix.isEmpty()) {
        prefix = ensureTrailingSlash(prefix);
        addParentDirs(null, prefix, zOut, "", dirMode);
    }

    try (ZipFile zipFile = getZipFile(archiveFileSet)) {
        File baseDir = getBaseDir(fileset, archiveFileSet);
        boolean dealingWithFiles = (archiveFileSet == null || archiveFileSet.getSrc(getProject()) == null);

        for (Resource resource : resources) {
            processResource(resource, fullpath, prefix, baseDir, zOut, dirMode, fileMode, zipFile, archiveFileSet, dealingWithFiles);
        }
    }
}

private ArchiveFileSet extractArchiveFileSet(FileSet fileset) {
    return (fileset instanceof ArchiveFileSet) ? (ArchiveFileSet) fileset : null;
}

private String getPrefix(ArchiveFileSet archiveFileSet) {
    return (archiveFileSet != null) ? archiveFileSet.getPrefix(getProject()) : "";
}

private String getFullpath(ArchiveFileSet archiveFileSet) {
    return (archiveFileSet != null) ? archiveFileSet.getFullpath(getProject()) : "";
}

private int getDirMode(ArchiveFileSet archiveFileSet) {
    return (archiveFileSet != null) ? archiveFileSet.getDirMode(getProject()) : ArchiveFileSet.DEFAULT_DIR_MODE;
}

private int getFileMode(ArchiveFileSet archiveFileSet) {
    return (archiveFileSet != null) ? archiveFileSet.getFileMode(getProject()) : ArchiveFileSet.DEFAULT_FILE_MODE;
}

private void validateAttributes(String prefix, String fullpath, Resource[] resources) {
    if (!prefix.isEmpty() && !fullpath.isEmpty()) {
        throw new BuildException("Both prefix and fullpath attributes must not be set on the same fileset.");
    }
    if (resources.length != 1 && !fullpath.isEmpty()) {
        throw new BuildException("fullpath attribute may only be specified for filesets that specify a single file.");
    }
}

private String ensureTrailingSlash(String prefix) {
    return (!prefix.endsWith("/") && !prefix.endsWith("\\")) ? prefix + "/" : prefix;
}

private ZipFile getZipFile(ArchiveFileSet archiveFileSet) throws IOException {
    return (archiveFileSet instanceof ZipFileSet) ? new ZipFile(archiveFileSet.getSrc(getProject()), encoding) : null;
}

private File getBaseDir(FileSet fileset, ArchiveFileSet archiveFileSet) {
    return (archiveFileSet == null || archiveFileSet.getSrc(getProject()) == null) ? fileset.getDir(getProject()) : null;
}

private void processResource(Resource resource, String fullpath, String prefix, File baseDir, ZipOutputStream zOut, int dirMode, int fileMode, ZipFile zipFile, ArchiveFileSet archiveFileSet, boolean dealingWithFiles) throws IOException {
    String name = resolveResourceName(resource, fullpath);
    if (name.isEmpty()) {
        return;
    }

    if (resource.isDirectory()) {
        processDirectoryResource(resource, name, prefix, baseDir, zOut, dirMode, zipFile, archiveFileSet);
    } else {
        processFileResource(resource, name, prefix, baseDir, zOut, dirMode, fileMode, zipFile, archiveFileSet, dealingWithFiles);
    }
}

private String resolveResourceName(Resource resource, String fullpath) {
    return (!fullpath.isEmpty()) ? fullpath : resource.getName().replace(File.separatorChar, '/');
}

private void processDirectoryResource(Resource resource, String name, String prefix, File baseDir, ZipOutputStream zOut, int dirMode, ZipFile zipFile, ArchiveFileSet archiveFileSet) throws IOException {
    if (doFilesonly) {
        return;
    }
    int thisDirMode = (archiveFileSet != null && archiveFileSet.hasDirModeBeenSet()) ? dirMode : getUnixMode(resource, zipFile, dirMode);
    addDirectoryResource(resource, name, prefix, baseDir, zOut, dirMode, thisDirMode);
}

private void processFileResource(Resource resource, String name, String prefix, File baseDir, ZipOutputStream zOut, int dirMode, int fileMode, ZipFile zipFile, ArchiveFileSet archiveFileSet, boolean dealingWithFiles) throws IOException {
    addParentDirs(baseDir, name, zOut, prefix, dirMode);

    if (dealingWithFiles) {
        File file = FILE_UTILS.resolveFile(baseDir, resource.getName());
        zipFile(file, zOut, prefix + name, fileMode);
    } else {
        int thisFileMode = (archiveFileSet != null && archiveFileSet.hasFileModeBeenSet()) ? fileMode : getUnixMode(resource, zipFile, fileMode);
        addResource(resource, name, prefix, zOut, thisFileMode, zipFile, (archiveFileSet == null) ? null : archiveFileSet.getSrc(getProject()));
    }
}