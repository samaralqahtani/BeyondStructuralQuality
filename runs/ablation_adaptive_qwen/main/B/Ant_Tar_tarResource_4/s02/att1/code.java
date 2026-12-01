protected void tarResource(Resource r, TarOutputStream tOut, String vPath,
                           TarFileSet tarFileSet)
    throws IOException
{
    if (!r.isExists()) {
        return;
    }

    vPath = processVirtualPath(r, vPath, tarFileSet);
    
    if (vPath == null) {
        // Path was invalid (empty or would result in empty entry)
        return;
    }

    if (!isValidPathLength(vPath)) {
        return;
    }

    TarEntry te = createTarEntry(r, vPath, tarFileSet);
    
    InputStream in = null;
    try {
        tOut.putNextEntry(te);

        if (!r.isDirectory()) {
            in = r.getInputStream();
            transferData(in, tOut);
        }

        tOut.closeEntry();
    } finally {
        FileUtils.close(in);
    }
}

private String processVirtualPath(Resource r, String vPath, TarFileSet tarFileSet) {
    if (tarFileSet != null) {
        String fullpath = tarFileSet.getFullpath(getProject());
        if (fullpath.length() > 0) {
            vPath = fullpath;
        } else {
            // don't add "" to the archive
            if (vPath.length() <= 0) {
                return null;
            }

            String prefix = tarFileSet.getPrefix(getProject());
            // '/' is appended for compatibility with the zip task.
            if (prefix.length() > 0 && !prefix.endsWith("/")) {
                prefix = prefix + "/";
            }
            vPath = prefix + vPath;
        }

        boolean preserveLeadingSlashes = tarFileSet.getPreserveLeadingSlashes();

        if (vPath.startsWith("/") && !preserveLeadingSlashes) {
            int l = vPath.length();
            if (l <= 1) {
                // we would end up adding "" to the archive
                return null;
            }
            vPath = vPath.substring(1, l);
        }
    }

    if (r.isDirectory() && !vPath.endsWith("/")) {
        vPath += "/";
    }
    
    return vPath;
}

private boolean isValidPathLength(String vPath) {
    if (vPath.length() < TarConstants.NAMELEN) {
        return true;
    }
    
    if (longFileMode.isOmitMode()) {
        log("Omitting: " + vPath, Project.MSG_INFO);
        return false;
    } else if (longFileMode.isWarnMode()) {
        log("Entry: " + vPath + " longer than "
            + TarConstants.NAMELEN + " characters.",
            Project.MSG_WARN);
        if (!longWarningGiven) {
            log("Resulting tar file can only be processed "
                + "successfully by GNU compatible tar commands",
                Project.MSG_WARN);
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

private TarEntry createTarEntry(Resource r, String vPath, TarFileSet tarFileSet) 
    throws IOException {
    
    boolean preserveLeadingSlashes = (tarFileSet != null) ? 
        tarFileSet.getPreserveLeadingSlashes() : false;
        
    TarEntry te = new TarEntry(vPath, preserveLeadingSlashes);
    te.setModTime(r.getLastModified());
    
    // Set permissions and user/group info from resource
    setResourceAttributes(r, te);
    
    // Override with tarFileSet settings if provided
    if (tarFileSet != null) {
        setTarFileSetAttributes(tarFileSet, te, r.isDirectory());
    }
    
    return te;
}

private void setResourceAttributes(Resource r, TarEntry te) {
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
}

private void setTarFileSetAttributes(TarFileSet tarFileSet, TarEntry te, boolean isDirectory) {
    if (!isDirectory) {
        if (tarFileSet.hasFileModeBeenSet()) {
            te.setMode(tarFileSet.getMode());
        }
        
        if (r.size() > TarConstants.MAXSIZE) {
            throw new BuildException(
                "Resource: " + r + " larger than "
                + TarConstants.MAXSIZE + " bytes.");
        }
        te.setSize(r.getSize());
    } else if (tarFileSet.hasDirModeBeenSet()) {
        te.setMode(tarFileSet.getDirMode(getProject()));
    }

    // Set user/group attributes if explicitly set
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

private void transferData(InputStream in, TarOutputStream tOut) throws IOException {
    byte[] buffer = new byte[BUFFER_SIZE];
    int count = 0;
    do {
        tOut.write(buffer, 0, count);
        count = in.read(buffer, 0, buffer.length);
    } while (count != -1);
}