protected void tarResource(Resource r, TarOutputStream tOut, String vPath,
                           TarFileSet tarFileSet)
    throws IOException {

    if (!shouldProcessResource(r, vPath)) {
        return;
    }

    vPath = calculateVirtualPath(r, vPath, tarFileSet);
    
    if (!validatePathLength(vPath)) {
        return;
    }

    TarEntry te = createTarEntry(r, vPath, tarFileSet);
    configureTarEntryPermissions(r, te, tarFileSet);

    processTarEntry(tOut, r, te);
}

private boolean shouldProcessResource(Resource r, String vPath) {
    return r.isExists() && vPath != null && vPath.length() > 0;
}

private String calculateVirtualPath(Resource r, String vPath, TarFileSet tarFileSet) {
    if (tarFileSet == null) {
        return adjustDirectoryPath(r, vPath);
    }

    String resultPath = vPath;
    boolean preserveLeadingSlashes = tarFileSet.getPreserveLeadingSlashes();

    String fullpath = tarFileSet.getFullpath(this.getProject());
    if (fullpath.length() > 0) {
        resultPath = fullpath;
    } else {
        resultPath = buildPrefixedPath(tarFileSet, vPath);
        
        if (resultPath.length() <= 0) {
            return resultPath; // Empty path
        }

        if (resultPath.startsWith("/") && !preserveLeadingSlashes) {
            resultPath = removeLeadingSlash(resultPath);
        }
    }

    return adjustDirectoryPath(r, resultPath);
}

private String buildPrefixedPath(TarFileSet tarFileSet, String vPath) {
    String prefix = tarFileSet.getPrefix(this.getProject());
    // '/' is appended for compatibility with the zip task.
    if (prefix.length() > 0 && !prefix.endsWith("/")) {
        prefix = prefix + "/";
    }
    return prefix + vPath;
}

private String removeLeadingSlash(String path) {
    int length = path.length();
    if (length <= 1) {
        return ""; // Would result in empty path
    }
    return path.substring(1, length);
}

private String adjustDirectoryPath(Resource r, String vPath) {
    if (r.isDirectory() && !vPath.endsWith("/")) {
        return vPath + "/";
    }
    return vPath;
}

private boolean validatePathLength(String vPath) {
    if (vPath.length() < TarConstants.NAMELEN) {
        return true;
    }

    if (longFileMode.isOmitMode()) {
        log("Omitting: " + vPath, Project.MSG_INFO);
        return false;
    } else if (longFileMode.isWarnMode()) {
        handleLongPathWarning(vPath);
        return true;
    } else if (longFileMode.isFailMode()) {
        throw new BuildException("Entry: " + vPath
                + " longer than " + TarConstants.NAMELEN
                + "characters.", getLocation());
    }
    return true;
}

private void handleLongPathWarning(String vPath) {
    log("Entry: " + vPath + " longer than "
        + TarConstants.NAMELEN + " characters.",
        Project.MSG_WARN);
    if (!longWarningGiven) {
        log("Resulting tar file can only be processed "
            + "successfully by GNU compatible tar commands",
            Project.MSG_WARN);
        longWarningGiven = true;
    }
}

private TarEntry createTarEntry(Resource r, String vPath, TarFileSet tarFileSet) {
    boolean preserveLeadingSlashes = (tarFileSet != null) ? 
        tarFileSet.getPreserveLeadingSlashes() : false;
    TarEntry te = new TarEntry(vPath, preserveLeadingSlashes);
    te.setModTime(r.getLastModified());
    return te;
}

private void configureTarEntryPermissions(Resource r, TarEntry te, TarFileSet tarFileSet) {
    // Preserve existing permissions from archive resources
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
    if (!r.isDirectory() && tarFileSet != null && tarFileSet.hasFileModeBeenSet()) {
        te.setMode(tarFileSet.getMode());
    } else if (r.isDirectory() && tarFileSet != null && tarFileSet.hasDirModeBeenSet()) {
        te.setMode(tarFileSet.getDirMode(this.getProject()));
    }

    // Apply user/group settings from tarFileSet if present
    if (tarFileSet != null) {
        applyTarFileSetMetadata(te, tarFileSet);
    }
}

private void applyTarFileSetMetadata(TarEntry te, TarFileSet tarFileSet) {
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

private void processTarEntry(TarOutputStream tOut, Resource r, TarEntry te) 
        throws IOException {
    InputStream in = null;
    try {
        tOut.putNextEntry(te);

        if (!r.isDirectory()) {
            processFileContent(tOut, r);
        }

        tOut.closeEntry();
    } finally {
        FileUtils.close(in);
    }
}

private void processFileContent(TarOutputStream tOut, Resource r) throws IOException {
    if (r.size() > TarConstants.MAXSIZE) {
        throw new BuildException(
            "Resource: " + r + " larger than "
            + TarConstants.MAXSIZE + " bytes.");
    }

    InputStream in = r.getInputStream();
    try {
        byte[] buffer = new byte[BUFFER_SIZE];
        int count;
        while ((count = in.read(buffer, 0, buffer.length)) != -1) {
            tOut.write(buffer, 0, count);
        }
    } finally {
        FileUtils.close(in);
    }
}