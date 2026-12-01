*/
    protected final void addResources(FileSet fileset, Resource[] resources,
                                      ZipOutputStream zOut)
        throws IOException
{
        ArchiveFileSet archiveFileSet = getArchiveFileSet(fileset);
        validateFileSetAttributes(archiveFileSet, resources, fileset);
        
        String prefix = getPrefix(archiveFileSet);
        String fullpath = getFullpath(archiveFileSet);
        int dirMode = getDirMode(archiveFileSet);
        int fileMode = getFileMode(archiveFileSet);
        
        handlePrefixPath(prefix, fullpath, zOut, dirMode);
        
        processResources(fileset, resources, zOut, archiveFileSet, 
                         prefix, fullpath, dirMode, fileMode);
    }
    
    private ArchiveFileSet getArchiveFileSet(FileSet fileset) {
        return fileset instanceof ArchiveFileSet ? (ArchiveFileSet) fileset : null;
    }
    
    private String getPrefix(ArchiveFileSet archiveFileSet) {
        if (archiveFileSet != null) {
            return archiveFileSet.getPrefix(getProject());
        }
        return "";
    }
    
    private String getFullpath(ArchiveFileSet archiveFileSet) {
        if (archiveFileSet != null) {
            return archiveFileSet.getFullpath(getProject());
        }
        return "";
    }
    
    private int getDirMode(ArchiveFileSet archiveFileSet) {
        if (archiveFileSet != null) {
            return archiveFileSet.getDirMode(getProject());
        }
        return ArchiveFileSet.DEFAULT_DIR_MODE;
    }
    
    private int getFileMode(ArchiveFileSet archiveFileSet) {
        if (archiveFileSet != null) {
            return archiveFileSet.getFileMode(getProject());
        }
        return ArchiveFileSet.DEFAULT_FILE_MODE;
    }
    
    private void validateFileSetAttributes(ArchiveFileSet archiveFileSet, 
                                          Resource[] resources, 
                                          FileSet fileset) {
        String prefix = getPrefix(archiveFileSet);
        String fullpath = getFullpath(archiveFileSet);
        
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
    
    private void handlePrefixPath(String prefix, String fullpath, 
                                 ZipOutputStream zOut, int dirMode) 
            throws IOException {
        if (prefix.length() > 0) {
            if (!prefix.endsWith("/") && !prefix.endsWith("\\")) {
                prefix += "/";
            }
            addParentDirs(null, prefix, zOut, "", dirMode);
        }
    }
    
    private void processResources(FileSet fileset, Resource[] resources,
                                  ZipOutputStream zOut, 
                                  ArchiveFileSet archiveFileSet,
                                  String prefix, String fullpath,
                                  int dirMode, int fileMode) 
            throws IOException {
        ZipFile zf = null;
        try {
            boolean dealingWithFiles = isDealingWithFiles(archiveFileSet, fileset);
            File base = getFileBase(archiveFileSet, fileset, zf);
            
            if (archiveFileSet != null && archiveFileSet.getSrc(getProject()) != null 
                && archiveFileSet instanceof ZipFileSet) {
                zf = new ZipFile(archiveFileSet.getSrc(getProject()), encoding);
            }
            
            for (Resource resource : resources) {
                processSingleResource(resource, zOut, archiveFileSet, 
                                    prefix, fullpath, dirMode, fileMode,
                                    dealingWithFiles, base, zf);
            }
        } finally {
            closeZipFile(zf);
        }
    }
    
    private boolean isDealingWithFiles(ArchiveFileSet archiveFileSet, FileSet fileset) {
        return archiveFileSet == null || archiveFileSet.getSrc(getProject()) == null;
    }
    
    private File getFileBase(ArchiveFileSet archiveFileSet, FileSet fileset, ZipFile zf) {
        if (isDealingWithFiles(archiveFileSet, fileset)) {
            return fileset.getDir(getProject());
        }
        return null;
    }
    
    private void processSingleResource(Resource resource, 
                                      ZipOutputStream zOut,
                                      ArchiveFileSet archiveFileSet,
                                      String prefix, String fullpath,
                                      int dirMode, int fileMode,
                                      boolean dealingWithFiles, 
                                      File base, ZipFile zf) 
            throws IOException {
        String name = getResourceName(resource, fullpath);
        
        if ("".equals(name)) {
            return;
        }
        
        if (resource.isDirectory()) {
            processDirectoryResource(resource, name, prefix, base, zOut, 
                                    archiveFileSet, dirMode, zf);
        } else {
            processFileResource(resource, name, prefix, zOut, archiveFileSet, 
                               fileMode, zf, base, dealingWithFiles);
        }
    }
    
    private String getResourceName(Resource resource, String fullpath) {
        String name;
        if (fullpath.length() > 0) {
            name = fullpath;
        } else {
            name = resource.getName();
        }
        return name.replace(File.separatorChar, '/');
    }
    
    private void processDirectoryResource(Resource resource, String name,
                                         String prefix, File base,
                                         ZipOutputStream zOut,
                                         ArchiveFileSet archiveFileSet,
                                         int dirMode, ZipFile zf) 
            throws IOException {
        if (doFilesonly) {
            return;
        }
        int thisDirMode = getEffectiveDirMode(archiveFileSet, resource, zf, dirMode);
        addDirectoryResource(resource, name, prefix, base, zOut, dirMode, thisDirMode);
    }
    
    private int getEffectiveDirMode(ArchiveFileSet archiveFileSet, 
                                   Resource resource, ZipFile zf, int dirMode) {
        return archiveFileSet != null && archiveFileSet.hasDirModeBeenSet()
            ? dirMode : getUnixMode(resource, zf, dirMode);
    }
    
    private void processFileResource(Resource resource, String name,
                                     String prefix, ZipOutputStream zOut,
                                     ArchiveFileSet archiveFileSet,
                                     int fileMode, ZipFile zf, 
                                     File base, boolean dealingWithFiles) 
            throws IOException {
        addParentDirs(base, name, zOut, prefix, fileMode);
        
        if (dealingWithFiles) {
            File f = FILE_UTILS.resolveFile(base, resource.getName());
            zipFile(f, zOut, prefix + name, fileMode);
        } else {
            int thisFileMode = getEffectiveFileMode(archiveFileSet, resource, zf, fileMode);
            addResource(resource, name, prefix, zOut, thisFileMode, zf,
                       archiveFileSet == null ? null : archiveFileSet.getSrc(getProject()));
        }
    }
    
    private int getEffectiveFileMode(ArchiveFileSet archiveFileSet, 
                                   Resource resource, ZipFile zf, int fileMode) {
        return archiveFileSet != null && archiveFileSet.hasFileModeBeenSet()
            ? fileMode : getUnixMode(resource, zf, fileMode);
    }
    
    private void closeZipFile(ZipFile zf) {
        if (zf != null) {
            try {
                zf.close();
            } catch (IOException e) {
                // Ignore close exceptions
            }
        }
    }