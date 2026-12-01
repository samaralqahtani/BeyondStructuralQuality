protected final void addResources(FileSet fileset, Resource[] resources,
                                  ZipOutputStream zOut)
    throws IOException {

    ArchiveFileSet archiveFileSet = getArchiveFileSet(fileset);
    String prefix = getPrefix(archiveFileSet);
    String fullpath = getFullpath(archiveFileSet);

    validatePathAttributes(prefix, fullpath, resources.length);

    int dirMode = getDirectoryMode(archiveFileSet);
    int fileMode = getFileMode(archiveFileSet);
    prefix = normalizePrefix(prefix);

    if (prefix.length() > 0) {
        addParentDirs(null, prefix, zOut, "", dirMode);
    }

    File source = archiveFileSet == null
        ? null : archiveFileSet.getSrc(getProject());
    File base = source == null ? fileset.getDir(getProject()) : null;
    ZipFile sourceZip = openSourceZip(archiveFileSet, source);

    try {
        addFileSetResources(resources, archiveFileSet, source, sourceZip,
                            base, prefix, fullpath, dirMode, fileMode, zOut);
    } finally {
        if (sourceZip != null) {
            sourceZip.close();
        }
    }
}

private ArchiveFileSet getArchiveFileSet(FileSet fileset) {
    return fileset instanceof ArchiveFileSet
        ? (ArchiveFileSet) fileset : null;
}

private String getPrefix(ArchiveFileSet fileset) {
    return fileset == null ? "" : fileset.getPrefix(getProject());
}

private String getFullpath(ArchiveFileSet fileset) {
    return fileset == null ? "" : fileset.getFullpath(getProject());
}

private int getDirectoryMode(ArchiveFileSet fileset) {
    return fileset == null
        ? ArchiveFileSet.DEFAULT_DIR_MODE
        : fileset.getDirMode(getProject());
}

private int getFileMode(ArchiveFileSet fileset) {
    return fileset == null
        ? ArchiveFileSet.DEFAULT_FILE_MODE
        : fileset.getFileMode(getProject());
}

private void validatePathAttributes(String prefix, String fullpath,
                                    int resourceCount) {
    if (prefix.length() > 0 && fullpath.length() > 0) {
        throw new BuildException("Both prefix and fullpath attributes must"
                                 + " not be set on the same fileset.");
    }

    if (resourceCount != 1 && fullpath.length() > 0) {
        throw new BuildException("fullpath attribute may only be specified"
                                 + " for filesets that specify a single"
                                 + " file.");
    }
}

private String normalizePrefix(String prefix) {
    if (prefix.length() > 0
        && !prefix.endsWith("/")
        && !prefix.endsWith("\\")) {
        return prefix + "/";
    }
    return prefix;
}

private ZipFile openSourceZip(ArchiveFileSet fileset, File source)
    throws IOException {
    if (source != null && fileset instanceof ZipFileSet) {
        return new ZipFile(source, encoding);
    }
    return null;
}

private void addFileSetResources(Resource[] resources,
                                 ArchiveFileSet fileset,
                                 File source,
                                 ZipFile sourceZip,
                                 File base,
                                 String prefix,
                                 String fullpath,
                                 int dirMode,
                                 int fileMode,
                                 ZipOutputStream zOut)
    throws IOException {

    for (int i = 0; i < resources.length; i++) {
        Resource resource = resources[i];
        String name = getResourceName(resource, fullpath);

        if (name.length() == 0) {
            continue;
        }

        if (resource.isDirectory()) {
            addFileSetDirectory(resource, fileset, sourceZip, base, name,
                                prefix, dirMode, zOut);
        } else {
            addFileSetFile(resource, fileset, source, sourceZip, base, name,
                           prefix, dirMode, fileMode, zOut);
        }
    }
}

private String getResourceName(Resource resource, String fullpath) {
    String name = fullpath.length() > 0 ? fullpath : resource.getName();
    return name.replace(File.separatorChar, '/');
}

private void addFileSetDirectory(Resource resource,
                                 ArchiveFileSet fileset,
                                 ZipFile sourceZip,
                                 File base,
                                 String name,
                                 String prefix,
                                 int dirMode,
                                 ZipOutputStream zOut)
    throws IOException {

    if (doFilesonly) {
        return;
    }

    int resourceMode = fileset != null && fileset.hasDirModeBeenSet()
        ? dirMode : getUnixMode(resource, sourceZip, dirMode);

    addDirectoryResource(resource, name, prefix, base, zOut,
                         dirMode, resourceMode);
}

private void addFileSetFile(Resource resource,
                            ArchiveFileSet fileset,
                            File source,
                            ZipFile sourceZip,
                            File base,
                            String name,
                            String prefix,
                            int dirMode,
                            int fileMode,
                            ZipOutputStream zOut)
    throws IOException {

    addParentDirs(base, name, zOut, prefix, dirMode);

    if (source == null) {
        File file = FILE_UTILS.resolveFile(base, resource.getName());
        zipFile(file, zOut, prefix + name, fileMode);
        return;
    }

    int resourceMode = fileset != null && fileset.hasFileModeBeenSet()
        ? fileMode : getUnixMode(resource, sourceZip, fileMode);

    addResource(resource, name, prefix, zOut, resourceMode,
                sourceZip, source);
}