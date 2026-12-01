protected final void addResources(FileSet fileset, Resource[] resources,
                                  ZipOutputStream zOut)
    throws IOException {

    ArchiveFileSetInfo info = extractArchiveFileSetInfo(fileset);
    validatePrefixAndFullpath(info.prefix, info.fullpath, resources);
    
    if (info.prefix.length() > 0) {
        handlePrefixPath(info.prefix, zOut, info.dirMode);
    }

    ZipFile zf = null;
    try {
        ProcessingContext context = initializeProcessingContext(fileset, info.zfs);
        zf = context.zipFile;
        
        for (int i = 0; i < resources.length; i++) {
            processResource(resources[i], zOut, info, context, zf);
        }
    } finally {
        closeZipFile(zf);
    }
}

private ArchiveFileSetInfo extractArchiveFileSetInfo(FileSet fileset) {
    String prefix = "";
    String fullpath = "";
    int dirMode = ArchiveFileSet.DEFAULT_DIR_MODE;
    int fileMode = ArchiveFileSet.DEFAULT_FILE_MODE;
    ArchiveFileSet zfs = null;
    
    if (fileset instanceof ArchiveFileSet) {
        zfs = (ArchiveFileSet) fileset;
        prefix = zfs.getPrefix(getProject());
        fullpath = zfs.getFullpath(getProject());
        dirMode = zfs.getDirMode(getProject());
        fileMode = zfs.getFileMode(getProject());
    }
    
    return new ArchiveFileSetInfo(prefix, fullpath, dirMode, fileMode, zfs);
}

private void validatePrefixAndFullpath(String prefix, String fullpath, Resource[] resources) {
    if (prefix.length() > 0 && fullpath.length() > 0) {
        throw new BuildException("Both prefix and fullpath attributes must"
                                 + " not be set on the same fileset.");
    }

    if (resources.length != 1 && fullpath.length() > 0) {
        throw new BuildException("fullpath attribute may only be specified"
                                 + " for filesets that specify a single"
                                 + " file.");
    }
}

private void handlePrefixPath(String prefix, ZipOutputStream zOut, int dirMode) 
    throws IOException {
    if (!prefix.endsWith("/") && !prefix.endsWith("\\")) {
        prefix += "/";
    }
    addParentDirs(null, prefix, zOut, "", dirMode);
}

private ProcessingContext initializeProcessingContext(FileSet fileset, ArchiveFileSet zfs) 
    throws IOException {
    boolean dealingWithFiles = false;
    File base = null;
    ZipFile zf = null;
    
    if (zfs == null || zfs.getSrc(getProject()) == null) {
        dealingWithFiles = true;
        base = fileset.getDir(getProject());
    } else if (zfs instanceof ZipFileSet) {
        zf = new ZipFile(zfs.getSrc(getProject()), encoding);
    }
    
    return new ProcessingContext(dealingWithFiles, base, zf);
}

private void processResource(Resource resource, ZipOutputStream zOut, 
                           ArchiveFileSetInfo info, ProcessingContext context, 
                           ZipFile zf) throws IOException {
    String name = getResourceName(resource, info.fullpath);
    
    if ("".equals(name)) {
        return;
    }

    if (resource.isDirectory()) {
        processDirectoryResource(resource, name, info, context, zOut, zf);
    } else {
        processFileResource(resource, name, info, context, zOut, zf);
    }
}

private String getResourceName(Resource resource, String fullpath) {
    String name = fullpath.length() > 0 ? fullpath : resource.getName();
    return name.replace(File.separatorChar, '/');
}

private void processDirectoryResource(Resource resource, String name, 
                                    ArchiveFileSetInfo info, ProcessingContext context,
                                    ZipOutputStream zOut, ZipFile zf) throws IOException {
    if (doFilesonly) {
        return;
    }
    
    int thisDirMode = info.zfs != null && info.zfs.hasDirModeBeenSet()
        ? info.dirMode : getUnixMode(resource, zf, info.dirMode);
    addDirectoryResource(resource, name, info.prefix, context.base, zOut,
                         info.dirMode, thisDirMode);
}

private void processFileResource(Resource resource, String name, 
                               ArchiveFileSetInfo info, ProcessingContext context,
                               ZipOutputStream zOut, ZipFile zf) throws IOException {
    addParentDirs(context.base, name, zOut, info.prefix, info.dirMode);

    if (context.dealingWithFiles) {
        File f = FILE_UTILS.resolveFile(context.base, resource.getName());
        zipFile(f, zOut, info.prefix + name, info.fileMode);
    } else {
        int thisFileMode = info.zfs != null && info.zfs.hasFileModeBeenSet()
            ? info.fileMode : getUnixMode(resource, zf, info.fileMode);
        addResource(resource, name, info.prefix, zOut, thisFileMode, zf,
                    info.zfs == null ? null : info.zfs.getSrc(getProject()));
    }
}

private void closeZipFile(ZipFile zf) throws IOException {
    if (zf != null) {
        zf.close();
    }
}

private static class ArchiveFileSetInfo {
    final String prefix;
    final String fullpath;
    final int dirMode;
    final int fileMode;
    final ArchiveFileSet zfs;
    
    ArchiveFileSetInfo(String prefix, String fullpath, int dirMode, 
                      int fileMode, ArchiveFileSet zfs) {
        this.prefix = prefix;
        this.fullpath = fullpath;
        this.dirMode = dirMode;
        this.fileMode = fileMode;
        this.zfs = zfs;
    }
}

private static class ProcessingContext {
    final boolean dealingWithFiles;
    final File base;
    final ZipFile zipFile;
    
    ProcessingContext(boolean dealingWithFiles, File base, ZipFile zipFile) {
        this.dealingWithFiles = dealingWithFiles;
        this.base = base;
        this.zipFile = zipFile;
    }
}