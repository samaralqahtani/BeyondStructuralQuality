protected void tarResource(Resource r, TarOutputStream tOut, String vPath,
                           TarFileSet tarFileSet)
    throws IOException
{
    if (!r.isExists()) {
        return;
    }

    String processedPath = processVirtualPath(r, vPath, tarFileSet);
    if (processedPath == null) {
        return;
    }

    handleLongFilePath(processedPath);

    TarEntry te = createTarEntry(r, processedPath, tarFileSet);
    setTarEntryPermissions(r, te, tarFileSet);

    writeTarEntry(tOut, r, te);
}

private String processVirtualPath(Resource r, String vPath, TarFileSet tarFileSet) {
    if (tarFileSet == null) {
        return r.isDirectory() && !vPath.endsWith("/") ? vPath + "/" : vPath;
    }

    String fullpath = tarFileSet.getFullpath(getProject());
    String resultPath;
    
    if (fullpath.length() > 0) {
        resultPath = fullpath;
    } else {
        if (vPath.length() <= 0) {
            return null;
        }

        String prefix = tarFileSet.getPrefix(getProject());
        if (prefix.length() > 0 && !prefix.endsWith("/")) {
            prefix = prefix + "/";
        }
        resultPath = prefix + vPath;
    }

    boolean preserveLeadingSlashes = tarFileSet.getPreserveLeadingSlashes();
    if (resultPath.startsWith("/") && !preserveLeadingSlashes) {
        int length = resultPath.length();
        if (length <= 1) {
            return null;
        }
        resultPath = resultPath.substring(1, length);
    }

    if (r.isDirectory() && !resultPath.endsWith("/")) {
        resultPath += "/";
    }

    return resultPath;
}

private void handleLongFilePath(String vPath) {
    if (vPath.length() < TarConstants.NAMELEN) {
        return;
    }

    if (longFileMode.isOmitMode()) {
        log("Omitting: " + vPath, Project.MSG_INFO);
        throw new LongPathOmitException();
    } else if (longFileMode.isWarnMode()) {
        log("Entry: " + vPath + " longer than " + TarConstants.NAMELEN + " characters.", Project.MSG_WARN);
        if (!longWarningGiven) {
            log("Resulting tar file can only be processed successfully by GNU compatible tar commands", Project.MSG_WARN);
            longWarningGiven = true;
        }
    } else if (longFileMode.isFailMode()) {
        throw new BuildException("Entry: " + vPath + " longer than " + TarConstants.NAMELEN + "characters.", getLocation());
    }
}

private TarEntry createTarEntry(Resource r, String vPath, TarFileSet tarFileSet) {
    boolean preserveLeadingSlashes = tarFileSet != null && tarFileSet.getPreserveLeadingSlashes();
    TarEntry te = new TarEntry(vPath, preserveLeadingSlashes);
    te.setModTime(r.getLastModified());
    return te;
}

private void setTarEntryPermissions(Resource r, TarEntry te, TarFileSet tarFileSet) {
    setBasePermissions(r, te);
    setSizeAndOverridePermissions(r, te, tarFileSet);
    setTarFileSetPermissions(te, tarFileSet);
}

private void setBasePermissions(Resource r, TarEntry te) {
    if (!(r instanceof ArchiveResource)) {
        return;
    }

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

private void setSizeAndOverridePermissions(Resource r, TarEntry te, TarFileSet tarFileSet) {
    if (!r.isDirectory()) {
        if (r.size() > TarConstants.MAXSIZE) {
            throw new BuildException("Resource: " + r + " larger than " + TarConstants.MAXSIZE + " bytes.");
        }
        te.setSize(r.getSize());

        if (tarFileSet != null && tarFileSet.hasFileModeBeenSet()) {
            te.setMode(tarFileSet.getMode());
        }
    } else if (tarFileSet != null && tarFileSet.hasDirModeBeenSet()) {
        te.setMode(tarFileSet.getDirMode(getProject()));
    }
}

private void setTarFileSetPermissions(TarEntry te, TarFileSet tarFileSet) {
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

private void writeTarEntry(TarOutputStream tOut, Resource r, TarEntry te) throws IOException {
    InputStream in = null;
    try {
        tOut.putNextEntry(te);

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

private static class LongPathOmitException extends RuntimeException {
    private static final long serialVersionUID = 1L;
}