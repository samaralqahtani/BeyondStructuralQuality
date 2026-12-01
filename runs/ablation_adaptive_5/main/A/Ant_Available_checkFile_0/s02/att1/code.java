private boolean checkFile() {
    if (filepath == null) {
        return checkFile(file, filename);
    }

    for (String pathName : filepath.list()) {
        log("Searching " + pathName, Project.MSG_VERBOSE);

        File path = new File(pathName);
        if (matchesListedPath(path, pathName)) {
            return matchesRequestedType(path);
        }

        File parent = path.getParentFile();
        if (matchesParent(parent)) {
            return matchesRequestedParentType(parent);
        }

        if (path.isDirectory()
                && checkFile(new File(path, filename), filename + " in " + path)) {
            return true;
        }

        if (searchParentDirectories(parent)) {
            return true;
        }
    }

    return false;
}

private boolean matchesListedPath(File path, String pathName) {
    return path.exists()
            && (filename.equals(pathName) || filename.equals(path.getName()));
}

private boolean matchesParent(File parent) {
    return parent != null
            && parent.exists()
            && filename.equals(parent.getAbsolutePath());
}

private boolean matchesRequestedType(File path) {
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

private boolean matchesRequestedParentType(File parent) {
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
        if (checkFile(new File(parent, filename), filename + " in " + parent)) {
            return true;
        }
        parent = parent.getParentFile();
    }

    return false;
}