private boolean checkFile() {
    if (filepath == null) {
        return checkFile(file, filename);
    } else {
        return checkFilePaths(filepath.list());
    }
}

private boolean checkFilePaths(String[] paths) {
    for (String pathName : paths) {
        log("Searching " + pathName, Project.MSG_VERBOSE);
        File path = new File(pathName);
        if (isPathExistsAndFileNameMatches(path, pathName)) {
            return true;
        }
        File parent = path.getParentFile();
        if (isParentExistsAndFileNameMatches(parent)) {
            return true;
        }
        if (isPathExistsAndIsDirectory(path) && checkFile(new File(path, filename), filename + " in " + path)) {
            return true;
        }
        if (searchParents && checkParents(parent)) {
            return true;
        }
    }
    return false;
}

private boolean isPathExistsAndFileNameMatches(File path, String pathName) {
    if (path.exists() && (filename.equals(pathName) || filename.equals(path.getName()))) {
        return checkTypeAndLog(path);
    }
    return false;
}

private boolean isParentExistsAndFileNameMatches(File parent) {
    if (parent != null && parent.exists() && filename.equals(parent.getAbsolutePath())) {
        return checkTypeAndLog(parent);
    }
    return false;
}

private boolean checkTypeAndLog(File file) {
    if (type == null) {
        log("Found: " + file, Project.MSG_VERBOSE);
        return true;
    } else if ((type.isDir() && file.isDirectory()) || (type.isFile() && file.isFile())) {
        log("Found " + (file.isDirectory() ? "directory: " : "file: ") + file, Project.MSG_VERBOSE);
        return true;
    }
    return false;
}

private boolean isPathExistsAndIsDirectory(File path) {
    return path.exists() && path.isDirectory();
}

private boolean checkParents(File parent) {
    while (parent != null && parent.exists()) {
        if (checkFile(new File(parent, filename), filename + " in " + parent)) {
            return true;
        }
        parent = parent.getParentFile();
    }
    return false;
}