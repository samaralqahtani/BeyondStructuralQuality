protected void tarResource(Resource r, TarOutputStream tOut, String vPath,
                           TarFileSet tarFileSet)
    throws IOException
{
    if (!shouldIncludeResource(r, vPath)) {
        return;
    }

    vPath = calculateVirtualPath(vPath, tarFileSet);
    
    if (vPath == null || vPath.length() == 0) {
        return;
    }

    if (!handleLongFileName(vPath)) {
        return;
    }

    TarEntry te = createTarEntry(r, vPath, tarFileSet);
    
    InputStream in = null;
    try {
        tOut.putNextEntry(te);

        if (!r.isDirectory()) {
            in = r.getInputStream();
            copyResourceToTar(tOut, in);
        }

        tOut.closeEntry();
    } finally {
        FileUtils.close(in);
    }
}

private boolean shouldIncludeResource(Resource r, String vPath) {
    return r.isExists() && (vPath.length() > 0 || r.isDirectory());
}

private String calculateVirtualPath(String vPath, TarFileSet tarFileSet) {
    if (tarFileSet == null) {
        return vPath;
    }

    String fullpath = tarFileSet.getFullpath(getProject());
    if (fullpath.length() > 0) {
        return fullpath;
    }

    String prefix = tarFileSet.getPrefix(getProject());
    if (prefix.length() > 0 && !prefix.endsWith("/")) {
        prefix = prefix + "/";
    }
    vPath = prefix + vPath;

    boolean preserveLeadingSlashes = tarFileSet.getPreserveLeadingSlashes();
    if (vPath.startsWith("/") && !preserveLeadingSlashes) {
        int length = vPath.length();
        if (length <= 1) {
            return null;
        }
        vPath = vPath.substring(1, length);
    }

    return vPath;
}

private boolean handleLongFileName(String vPath) {
    if (vPath.length() < TarConstants.NAMELEN) {
        return true;
    }

    if (longFileMode.isOmitMode()) {
        log("Omitting: " + vPath, Project.MSG_INFO);
        return false;
    } else if (longFileMode.isWarnMode()) {
        log("Entry: " + vPath + " longer than " 
            + TarConstants.NAMELEN + " characters.", Project.MSG_WARN);
        if (!longWarningGiven) {
            log("Resulting tar file can only be processed "
                + "successfully by GNU compatible tar commands", Project.MSG_WARN);
            longWarningGiven = true;
        }
        return true;
    } else if (longFileMode.isFailMode()) {
        throw new BuildException("Entry: " + vPath
                + " longer than " + TarConstants.NAMELEN
                + "characters.", getLocation());
    }
    
    return true;
}

private TarEntry createTarEntry(Resource r, String vPath, TarFileSet tarFileSet) {
    boolean preserveLeadingSlashes = (tarFileSet != null) ? 
        tarFileSet.getPreserveLeadingSlashes() : false;
        
    if (r.isDirectory() && !vPath.endsWith("/")) {
        vPath += "/";
    }

    TarEntry te = new TarEntry(vPath, preserveLeadingSlashes);
    te.setModTime(r.getLastModified());

    setResourcePermissions(r, te, tarFileSet);
    setUserGroupInformation(te, tarFileSet);

    return te;
}

private void setResourcePermissions(Resource r, TarEntry te, TarFileSet tarFileSet) {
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

    if (!r.isDirectory()) {
        if (r.size() > TarConstants.MAXSIZE) {
            throw new BuildException(
                "Resource: " + r + " larger than "
                + TarConstants.MAXSIZE + " bytes.");
        }
        te.setSize(r.getSize());
        
        if (tarFileSet != null && tarFileSet.hasFileModeBeenSet()) {
            te.setMode(tarFileSet.getMode());
        }
    } else if (tarFileSet != null && tarFileSet.hasDirModeBeenSet()) {
        te.setMode(tarFileSet.getDirMode(getProject()));
    }
}

private void setUserGroupInformation(TarEntry te, TarFileSet tarFileSet) {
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

private void copyResourceToTar(TarOutputStream tOut, InputStream in) throws IOException {
    byte[] buffer = new byte[BUFFER_SIZE];
    int count = 0;
    while ((count = in.read(buffer, 0, buffer.length)) != -1) {
        tOut.write(buffer, 0, count);
    }
}