private boolean checkFile() {
    if (filepath == null) {
        return checkFile(file, filename);
    }

    String[] paths = filepath.list();
    for (int i = 0; i < paths.length; i++) { // Reverted to traditional for-loop for Java 1.4 compatibility
        String pathString = paths[i];
        log("Searching " + pathString, Project.MSG_VERBOSE);
        File path = new File(pathString);

        if (isMatchingFileOrDirectory(path, pathString)) {
            return true;
        }

        File parent = path.getParentFile();
        if (isMatchingParentDirectory(parent)) {
            return true;
        }

        if (isMatchingFileInDirectory(path)) {
            return true;
        }

        if (searchParents && isMatchingFileInParentHierarchy(parent)) {
            return true;
        }
    }
    return false;
}

private boolean isMatchingFileOrDirectory(File path, String pathString) {
    if (path.exists() && (filename.equals(pathString) || filename.equals(path.getName()))) {
        return logAndReturnIfTypeMatches(path);
    }
    return false;
}

private boolean isMatchingParentDirectory(File parent) {
    if (parent != null && parent.exists() && filename.equals(parent.getAbsolutePath())) {
        return logAndReturnIfTypeMatches(parent);
    }
    return false;
}

private boolean isMatchingFileInDirectory(File path) {
    if (path.exists() && path.isDirectory()) {
        return checkFile(new File(path, filename), filename + " in " + path);
    }
    return false;
}

private boolean isMatchingFileInParentHierarchy(File parent) {
    while (parent != null && parent.exists()) {
        if (checkFile(new File(parent, filename), filename + " in " + parent)) {
            return true;
        }
        parent = parent.getParentFile();
    }
    return false;
}

private boolean logAndReturnIfTypeMatches(File file) {
    if (type == null) {
        log("Found: " + file, Project.MSG_VERBOSE);
        return true;
    } else if (type.isDir() && file.isDirectory()) {
        log("Found directory: " + file, Project.MSG_VERBOSE);
        return true;
    } else if (type.isFile() && file.isFile()) {
        log("Found file: " + file, Project.MSG_VERBOSE);
        return true;
    }
    return false;
}