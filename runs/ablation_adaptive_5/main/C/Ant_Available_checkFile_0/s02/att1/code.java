private boolean checkFile() {
    if (filepath == null) {
        return checkFile(file, filename);
    }

    String[] paths = filepath.list();
    for (int i = 0; i < paths.length; i++) {
        if (checkPath(paths[i])) {
            return true;
        }
    }
    return false;
}

private boolean checkPath(String pathName) {
    log("Searching " + pathName, Project.MSG_VERBOSE);

    File path = new File(pathName);
    if (isMatchingPath(path, pathName)) {
        return isRequestedType(path);
    }

    File parent = path.getParentFile();
    if (isMatchingParent(parent)) {
        return isRequestedParentType(parent);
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

private boolean isRequestedType(File path) {
    if (type == null) {
        log("Found: " + path, Project.MSG_VERBOSE);
        return true;
    }
    if (type.isDir() && path.isDirectory()) {
        log("Found directory: " + path, Project.MSG_VERBOSE);
        return true;
    }
    if (type.isFile() && path.isFile()) {
        log("Found file: " + path, Project.MSG_VERBOSE);
        return true;
    }
    return false;
}

private boolean isRequestedParentType(File parent) {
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