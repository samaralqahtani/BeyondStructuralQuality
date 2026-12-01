protected void tarResource(Resource r, TarOutputStream tOut, String vPath,
                           TarFileSet tarFileSet)
    throws IOException {

    if (!shouldIncludeResource(r, vPath)) {
        return;
    }

    String processedPath = processVirtualPath(r, vPath, tarFileSet);
    if (processedPath == null) {
        return;
    }

    if (!validatePathLength(processedPath)) {
        return;
    }

    TarEntry entry = createTarEntry(r, processedPath, tarFileSet);
    writeTarEntry(tOut, r, entry);
}

private boolean shouldIncludeResource(Resource r) {
    return r.isExists();
}

private boolean shouldIncludeResource(Resource r, String vPath) {
    return r.isExists() && (vPath.length() > 0 || (r.isDirectory() && !vPath.endsWith("/")));
}

private String processVirtualPath(Resource r, String vPath, TarFileSet tarFileSet) 
    throws IOException {
    
    boolean preserveLeadingSlashes = false;
    String resultPath = vPath;

    if (tarFileSet != null) {
        String fullpath = tarFileSet.getFullpath(getProject());
        if (fullpath.length() > 0) {
            resultPath = fullpath;
        } else {
            if (resultPath.length() <= 0) {
                return null;
            }

            String prefix = tarFileSet.getPrefix(getProject());
            if (prefix.length() > 0 && !prefix.endsWith("/")) {
                prefix = prefix + "/";
            }
            resultPath = prefix + resultPath;
        }

        preserveLeadingSlashes = tarFileSet.getPreserveLeadingSlashes();

        if (resultPath.startsWith("/") && !preserveLeadingSlashes) {
            int length = resultPath.length();
            if (length <= 1) {
                return null;
            }
            resultPath = resultPath.substring(1, length);
        }
    }

    if (r.isDirectory() && !resultPath.endsWith("/")) {
        resultPath += "/";
    }

    return resultPath;
}

private boolean validatePathLength(String path) {
    if (path.length() < TarConstants.NAMELEN) {
        return true;
    }

    if (longFileMode.isOmitMode()) {
        log("Omitting: " + path, Project.MSG_INFO);
        return false;
    } else if (longFileMode.isWarnMode()) {
        log("Entry: " + path + " longer than " + TarConstants.NAMELEN + " characters.",
            Project.MSG_WARN);
        if (!longWarningGiven) {
            log("Resulting tar file can only be processed "
                + "successfully by GNU compatible tar commands", Project.MSG_WARN);
            longWarningGiven = true;
        }
        return true;
    } else if (longFileMode.isFailMode()) {
        throw new BuildException("Entry: " + path + " longer than " + TarConstants.NAMELEN
                + "characters.", getLocation());
    }
    
    return true;
}

private TarEntry createTarEntry(Resource r, String path, TarFileSet tarFileSet) 
    throws IOException {
    
    boolean preserveLeadingSlashes = tarFileSet != null && 
        tarFileSet.getPreserveLeadingSlashes();
    TarEntry entry = new TarEntry(path, preserveLeadingSlashes);
    entry.setModTime(r.getLastModified());

    setEntryPermissions(r, entry, tarFileSet);
    return entry;
}

private void setEntryPermissions(Resource r, TarEntry entry, TarFileSet tarFileSet) 
    throws IOException {
    
    if (r instanceof ArchiveResource) {
        ArchiveResource ar = (ArchiveResource) r;
        entry.setMode(ar.getMode());
        
        if (r instanceof TarResource) {
            TarResource tr = (TarResource) r;
            entry.setUserName(tr.getUserName());
            entry.setUserId(tr.getUid());
            entry.setGroupName(tr.getGroup());
            entry.setGroupId(tr.getGid());
        }
    }

    if (!r.isDirectory()) {
        if (r.size() > TarConstants.MAXSIZE) {
            throw new BuildException(
                "Resource: " + r + " larger than " + TarConstants.MAXSIZE + " bytes.");
        }
        entry.setSize(r.getSize());
        
        if (tarFileSet != null && tarFileSet.hasFileModeBeenSet()) {
            entry.setMode(tarFileSet.getMode());
        }
    } else if (tarFileSet != null && tarFileSet.hasDirModeBeenSet()) {
        entry.setMode(tarFileSet.getDirMode(getProject()));
    }

    if (tarFileSet != null) {
        if (tarFileSet.hasUserNameBeenSet()) {
            entry.setUserName(tarFileSet.getUserName());
        }
        if (tarFileSet.hasGroupBeenSet()) {
            entry.setGroupName(tarFileSet.getGroup());
        }
        if (tarFileSet.hasUserIdBeenSet()) {
            entry.setUserId(tarFileSet.getUid());
        }
        if (tarFileSet.hasGroupIdBeenSet()) {
            entry.setGroupId(tarFileSet.getGid());
        }
    }
}

private void writeTarEntry(TarOutputStream tOut, Resource r, TarEntry entry) 
    throws IOException {
    
    InputStream in = null;
    try {
        tOut.putNextEntry(entry);

        if (!r.isDirectory()) {
            in = r.getInputStream();
            byte[] buffer = new byte[BUFFER_SIZE];
            int count;
            while ((count = in.read(buffer, 0, buffer.length)) != -1) {
                tOut.write(buffer, 0, count);
            }
        }

        tOut.closeEntry();
    } finally {
        FileUtils.close(in);
    }
}