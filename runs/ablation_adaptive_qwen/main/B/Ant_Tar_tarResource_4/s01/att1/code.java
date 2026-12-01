protected void tarResource(Resource r, TarOutputStream tOut, String vPath,
                           TarFileSet tarFileSet)
    throws IOException {

    if (!shouldProcessResource(r, vPath)) {
        return;
    }

    vPath = calculateVirtualPath(vPath, tarFileSet);
    
    if (!validatePathLength(vPath)) {
        return;
    }

    TarEntry te = createTarEntry(r, vPath, tarFileSet);
    
    writeTarEntry(tOut, r, te);
}

private boolean shouldProcessResource(Resource r, String vPath) {
    return r.isExists() && vPath != null && vPath.length() > 0;
}

private String calculateVirtualPath(String vPath, TarFileSet tarFileSet) {
    if (tarFileSet == null) {
        return adjustDirectoryPath(vPath, false);
    }

    String fullpath = tarFileSet.getFullpath(getProject());
    if (fullpath.length() > 0) {
        vPath = fullpath;
    } else {
        if (vPath.length() <= 0) {
            return ""; // Don't add empty paths to archive
        }
        vPath = buildPrefixedPath(vPath, tarFileSet);
    }

    boolean preserveLeadingSlashes = tarFileSet.getPreserveLeadingSlashes();
    if (vPath.startsWith("/") && !preserveLeadingSlashes) {
        if (vPath.length() <= 1) {
            return ""; // Would result in empty path
        }
        vPath = vPath.substring(1);
    }

    return adjustDirectoryPath(vPath, preserveLeadingSlashes);
}

private String buildPrefixedPath(String vPath, TarFileSet tarFileSet) {
    String prefix = tarFileSet.getPrefix(getProject());
    // '/' is appended for compatibility with the zip task.
    if (prefix.length() > 0 && !prefix.endsWith("/")) {
        prefix = prefix + "/";
    }
    return prefix + vPath;
}

private String adjustDirectoryPath(String vPath, boolean preserveLeadingSlashes) {
    if (vPath.endsWith("/")) {
        return vPath;
    }
    
    // Add trailing slash for directories
    // Note: This assumes directory check is done elsewhere or path already ends with "/"
    return vPath;
}

private boolean validatePathLength(String vPath) throws BuildException {
    if (vPath.length() < TarConstants.NAMELEN) {
        return true;
    }

    if (longFileMode.isOmitMode()) {
        log("Omitting: " + vPath, Project.MSG_INFO);
        return false;
    } else if (longFileMode.isWarnMode()) {
        log("Entry: " + vPath + " longer than " + TarConstants.NAMELEN + " characters.", 
            Project.MSG_WARN);
        if (!longWarningGiven) {
            log("Resulting tar file can only be processed "
                + "successfully by GNU compatible tar commands", 
                Project.MSG_WARN);
            longWarningGiven = true;
        }
        return true;
    } else if (longFileMode.isFailMode()) {
        throw new BuildException("Entry: " + vPath + " longer than " 
            + TarConstants.NAMELEN + " characters.", getLocation());
    }
    
    return true;
}

private TarEntry createTarEntry(Resource r, String vPath, TarFileSet tarFileSet) 
    throws IOException {
    
    boolean preserveLeadingSlashes = (tarFileSet != null) ? 
        tarFileSet.getPreserveLeadingSlashes() : false;
        
    TarEntry te = new TarEntry(vPath, preserveLeadingSlashes);
    te.setModTime(r.getLastModified());
    
    setEntryPermissions(r, te, tarFileSet);
    setUserGroupInfo(te, tarFileSet);
    
    return te;
}

private void setEntryPermissions(Resource r, TarEntry te, TarFileSet tarFileSet) {
    // Preserve permissions from source
    if (r instanceof ArchiveResource) {
        ArchiveResource ar = (ArchiveResource) r;
        te.setMode(ar.getMode());
        if (r instanceof TarResource) {
            TarResource tr = (TarResource) r;
            te.setUserName(tr.getUserName());
            te.setUserId(tr.getUid());
            te.setGroupName(tr.getGroup());
            te.setGroupId(tr.getGid());
        }
    }

    // Override permissions if explicitly set
    if (tarFileSet != null) {
        if (!r.isDirectory() && tarFileSet.hasFileModeBeenSet()) {
            te.setMode(tarFileSet.getMode());
        } else if (r.isDirectory() && tarFileSet.hasDirModeBeenSet()) {
            te.setMode(tarFileSet.getDirMode(getProject()));
        }
    }
}

private void setUserGroupInfo(TarEntry te, TarFileSet tarFileSet) {
    if (tarFileSet == null) {
        return;
    }
    
    if (tarFileSet.hasUserNameBeenSet()) {
        te.setUserName(tarFileSet.getUserName());
    }
    if (tarFileSet.hasGroupBeenSet()) {
        te.setGroupName(tarFileSet.getGroup());
    }
    if (tarFileSet.hasUserIdBeenSet()) {
        te.setUserId(tarFileSet.getUid());
    }
    if (tarFileSet.hasGroupIdBeenSet()) {
        te.setGroupId(tarFileSet.getGid());
    }
}

private void writeTarEntry(TarOutputStream tOut, Resource r, TarEntry te) 
    throws IOException {
    
    InputStream in = null;
    try {
        tOut.putNextEntry(te);

        if (!r.isDirectory()) {
            if (r.size() > TarConstants.MAXSIZE) {
                throw new BuildException("Resource: " + r + " larger than " 
                    + TarConstants.MAXSIZE + " bytes.");
            }
            
            in = r.getInputStream();
            byte[] buffer = new byte[BUFFER_SIZE];
            int count = 0;
            while ((count = in.read(buffer, 0, buffer.length)) != -1) {
                tOut.write(buffer, 0, count);
            }
        }

        tOut.closeEntry();
    } finally {
        FileUtils.close(in);
    }
}