protected final void addResources(FileSet fileset, Resource[] resources,
                                  ZipOutputStream zOut)
    throws IOException
{
    ArchiveFileSet zfs = getArchiveFileSet(fileset);
    String prefix = getPrefix(zfs);
    String fullpath = getFullpath(zfs);
    
    validatePrefixAndFullpath(prefix, fullpath, resources);
    
    if (prefix.length() > 0) {
        handlePrefixPath(prefix, zOut);
    }

    ZipFile zf = null;
    try {
        ResourceProcessingContext context = createContext(fileset, zfs, zOut);
        zf = context.zipFile;
        
        processResources(resources, context, prefix, fullpath, zfs, zf);
        
    } finally {
        closeZipFile(zf);
    }
}

private ArchiveFileSet getArchiveFileSet(FileSet fileset) {
    return fileset instanceof ArchiveFileSet ? (ArchiveFileSet) fileset : null;
}

private String getPrefix(ArchiveFileSet zfs) {
    if (zfs != null) {
        return zfs.getPrefix(getProject());
    }
    return "";
}

private String getFullpath(ArchiveFileSet zfs) {
    if (zfs != null) {
        return zfs.getFullpath(getProject());
    }
    return "";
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

private void handlePrefixPath(String prefix, ZipOutputStream zOut) 
    throws IOException {
    if (!prefix.endsWith("/") && !prefix.endsWith("\\")) {
        prefix += "/";
    }
    addParentDirs(null, prefix, zOut, "", ArchiveFileSet.DEFAULT_DIR_MODE);
}

private ResourceProcessingContext createContext(FileSet fileset, ArchiveFileSet zfs, 
                                               ZipOutputStream zOut) 
    throws IOException {
    ResourceProcessingContext context = new ResourceProcessingContext();
    context.base = fileset.getDir(getProject());
    context.zOut = zOut;
    
    if (zfs == null || zfs.getSrc(getProject()) == null) {
        context.dealingWithFiles = true;
    } else if (zfs instanceof ZipFileSet) {
        context.zipFile = new ZipFile(zfs.getSrc(getProject()), encoding);
    }
    
    return context;
}

private void processResources(Resource[] resources, ResourceProcessingContext context,
                             String prefix, String fullpath, ArchiveFileSet zfs, ZipFile zf) 
    throws IOException {
    for (int i = 0; i < resources.length; i++) {
        String name = getResourceName(resources[i], fullpath);
        name = name.replace(File.separatorChar, '/');
        
        if ("".equals(name)) {
            continue;
        }
        
        if (resources[i].isDirectory()) {
            processDirectoryResource(resources[i], name, prefix, context, zfs, zf);
        } else {
            processFileResource(resources[i], name, prefix, context, zfs, zf);
        }
    }
}

private String getResourceName(Resource resource, String fullpath) {
    if (fullpath.length() > 0) {
        return fullpath;
    }
    return resource.getName();
}

private void processDirectoryResource(Resource resource, String name, String prefix,
                                     ResourceProcessingContext context, 
                                     ArchiveFileSet zfs, ZipFile zf) 
    throws IOException {
    if (doFilesonly) {
        return;
    }
    
    int dirMode = ArchiveFileSet.DEFAULT_DIR_MODE;
    if (zfs != null) {
        dirMode = zfs.getDirMode(getProject());
    }
    
    int thisDirMode = zfs != null && zfs.hasDirModeBeenSet()
        ? dirMode : getUnixMode(resource, zf, dirMode);
        
    addDirectoryResource(resource, name, prefix, context.base, 
                         context.zOut, dirMode, thisDirMode);
}

private void processFileResource(Resource resource, String name, String prefix,
                                ResourceProcessingContext context,
                                ArchiveFileSet zfs, ZipFile zf) 
    throws IOException {
    addParentDirs(context.base, name, context.zOut, prefix, 
                  ArchiveFileSet.DEFAULT_DIR_MODE);
                  
    if (context.dealingWithFiles) {
        File f = FILE_UTILS.resolveFile(context.base, resource.getName());
        zipFile(f, context.zOut, prefix + name, 
                zfs != null ? zfs.getFileMode(getProject()) : ArchiveFileSet.DEFAULT_FILE_MODE);
    } else {
        int fileMode = ArchiveFileSet.DEFAULT_FILE_MODE;
        if (zfs != null) {
            fileMode = zfs.getFileMode(getProject());
        }
        
        int thisFileMode = zfs != null && zfs.hasFileModeBeenSet()
            ? fileMode : getUnixMode(resource, zf, fileMode);
            
        File srcFile = zfs == null ? null : zfs.getSrc(getProject());
        addResource(resource, name, prefix, context.zOut, 
                   thisFileMode, zf, srcFile);
    }
}

private void closeZipFile(ZipFile zf) throws IOException {
    if (zf != null) {
        zf.close();
    }
}

private static class ResourceProcessingContext {
    boolean dealingWithFiles = false;
    File base = null;
    ZipOutputStream zOut = null;
    ZipFile zipFile = null;
}