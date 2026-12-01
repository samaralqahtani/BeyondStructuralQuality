protected void tarResource(Resource r, TarOutputStream tOut, String vPath,
                           TarFileSet tarFileSet)
    throws IOException
{
    if (!r.isExists()) {
        return;
    }

    String effectivePath = determineEffectivePath(r, vPath, tarFileSet);
    if (effectivePath == null || effectivePath.isEmpty()) {
        return;
    }

    handleLongFileName(effectivePath);

    TarEntry te = createTarEntry(r, effectivePath, tarFileSet);
    setTarEntryPermissions(r, te, tarFileSet);

    writeTarEntry(tOut, r, te);
}

private String determineEffectivePath(Resource r, String vPath, TarFileSet tarFileSet) {
    if (tarFileSet == null) {
        return r.isDirectory() && !vPath.endsWith("/") ? vPath + "/" : vPath;
    }

    String effectivePath = vPath;
    boolean preserveLeadingSlashes = tarFileSet.getPreserveLeadingSlashes();

    String fullpath = tarFileSet.getFullpath(this.getProject());
    if (fullpath.length() > 0) {
        effectivePath = fullpath;
    } else {
        if (vPath.length() <= 0) {
            return null;
        }

        String prefix = tarFileSet.getPrefix(this.getProject());
        if (prefix.length() > 0 && !prefix.endsWith("/")) {
            prefix = prefix + "/";
        }
        effectivePath = prefix + vPath;
    }

    if (effectivePath.startsWith("/") && !preserveLeadingSlashes) {
        int length = effectivePath.length();
        if (length <= 1) {
            return null;
        }
        effectivePath = effectivePath.substring(1, length);
    }

    if (r.isDirectory() && !effectivePath.endsWith("/")) {
        effectivePath += "/";
    }

    return effectivePath;
}

private void handleLongFileName(String vPath) {
    if (vPath.length() < TarConstants.NAMELEN) {
        return;
    }

    if (longFileMode.isOmitMode()) {
        log("Omitting: " + vPath, Project.MSG_INFO);
        throw new OmitEntryException();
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
    } else if (longFileMode.isFailMode()) {
        throw new BuildException("Entry: " + vPath
                + " longer than " + TarConstants.NAMELEN
                + "characters.", getLocation());
    }
}

private TarEntry createTarEntry(Resource r, String effectivePath, TarFileSet tarFileSet) {
    boolean preserveLeadingSlashes = (tarFileSet != null) 
        ? tarFileSet.getPreserveLeadingSlashes() 
        : false;
    
    TarEntry te = new TarEntry(effectivePath, preserveLeadingSlashes);
    te.setModTime(r.getLastModified());
    return te;
}

private void setTarEntryPermissions(Resource r, TarEntry te, TarFileSet tarFileSet) {
    // Set permissions from resource if it's an ArchiveResource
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

    // Override permissions based on tarFileSet settings
    if (tarFileSet != null) {
        if (!r.isDirectory() && tarFileSet.hasFileModeBeenSet()) {
            te.setMode(tarFileSet.getMode());
        } else if (r.isDirectory() && tarFileSet.hasDirModeBeenSet()) {
            te.setMode(tarFileSet.getDirMode(this.getProject()));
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

    if (!r.isDirectory()) {
        if (r.size() > TarConstants.MAXSIZE) {
            throw new BuildException(
                "Resource: " + r + " larger than "
                + TarConstants.MAXSIZE + " bytes.");
        }
        te.setSize(r.getSize());
    }
}

private void writeTarEntry(TarOutputStream tOut, Resource r, TarEntry te) 
    throws IOException 
{
    InputStream in = null;
    try {
        tOut.putNextEntry(te);

        if (!r.isDirectory()) {
            in = r.getInputStream();
            byte[] buffer = new byte[BUFFER_SIZE];
            int count = 0;
            do {
                tOut.write(buffer, 0, count);
                count = in.read(buffer, 0, buffer.length);
            } while (count != -1);
        }

        tOut.closeEntry();
    } finally {
        FileUtils.close(in);
    }
}

private static class OmitEntryException extends RuntimeException {
    private static final long serialVersionUID = 1L;
}