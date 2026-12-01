private boolean checkFile() {
    if (filepath == null) {
        return checkFile(file, filename);
    }

    String[] paths = filepath.list();
    for (int i = 0; i < paths.length; i++) {
        if (checkFilepathEntry(paths[i])) {
            return true;
        }
    }
    return false;
}

private boolean checkFilepathEntry(String pathName) {
    log("Searching " + pathName, Project.MSG_VERBOSE);

    File path = new File(pathName);
    if (isMatchingPath(path, pathName)) {
        return logAndCheckType(path);
    }

    File parent = path.getParentFile();
    if (isMatchingParent(parent)) {
        return logAndCheckParentType(parent);
    }

    if (path.exists() && path.isDirectory()
        && checkFile(new File(path, filename), filename + " in " + path)) {
        return true;
    }

    return searchParentDirectories(parent);
}

private boolean isMatchingPath(File path, String pathName) {
    return path.exists()
        && (filename.equals(pathName) || filename.equals(path.getName()));
}

private boolean isMatchingParent(File parent) {
    return parent != null
        && parent.exists()
        && filename.equals(parent.getAbsolutePath());
}

private boolean logAndCheckType(File candidate) {
    if (type == null) {
        log("Found: " + candidate, Project.MSG_VERBOSE);
        return true;
    }
    if (type.isDir() && candidate.isDirectory()) {
        log("Found directory: " + candidate, Project.MSG_VERBOSE);
        return true;
    }
    if (type.isFile() && candidate.isFile()) {
        log("Found file: " + candidate, Project.MSG_VERBOSE);
        return true;
    }
    return false;
}

private boolean logAndCheckParentType(File parent) {
    if (type == null) {
        log("Found: " + parent, Project.MSG_VERBOSE);
        return true;
    }
    if (type.isDir()) {
        log("Found directory: " + parent, Project.MSG_VERBOSE);
        return true;
    }
    return false;
}

private boolean searchParentDirectories(File parent) {
    while (searchParents && parent != null && parent.exists()) {
        if (checkFile(new File(parent, filename),
                      filename + " in " + parent)) {
            return true;
        }
        parent = parent.getParentFile();
    }
    return false;
}