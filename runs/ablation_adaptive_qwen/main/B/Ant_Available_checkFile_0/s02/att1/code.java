private boolean checkFile() {
    if (filepath == null) {
        return checkFile(file, filename);
    } else {
        String[] paths = filepath.list();
        for (int i = 0; i < paths.length; ++i) {
            log("Searching " + paths[i], Project.MSG_VERBOSE);
            File path = new File(paths[i]);
            
            if (checkPathMatch(path, paths[i])) {
                return true;
            }
            
            File parent = path.getParentFile();
            if (checkParentMatch(parent)) {
                return true;
            }
            
            if (checkSimpleNameInPath(path)) {
                return true;
            }
            
            if (searchParents && checkSimpleNameInParents(parent)) {
                return true;
            }
        }
    }
    return false;
}

private boolean checkPathMatch(File path, String pathString) {
    if (path.exists() && (filename.equals(pathString) || filename.equals(path.getName()))) {
        if (type == null) {
            log("Found: " + path, Project.MSG_VERBOSE);
            return true;
        } else if (type.isDir() && path.isDirectory()) {
            log("Found directory: " + path, Project.MSG_VERBOSE);
            return true;
        } else if (type.isFile() && path.isFile()) {
            log("Found file: " + path, Project.MSG_VERBOSE);
            return true;
        }
        // not the requested type
    }
    return false;
}

private boolean checkParentMatch(File parent) {
    if (parent != null && parent.exists() && filename.equals(parent.getAbsolutePath())) {
        if (type == null) {
            log("Found: " + parent, Project.MSG_VERBOSE);
            return true;
        } else if (type.isDir()) {
            log("Found directory: " + parent, Project.MSG_VERBOSE);
            return true;
        }
        // not the requested type
    }
    return false;
}

private boolean checkSimpleNameInPath(File path) {
    if (path.exists() && path.isDirectory()) {
        return checkFile(new File(path, filename), filename + " in " + path);
    }
    return false;
}

private boolean checkSimpleNameInParents(File parent) {
    while (parent != null && parent.exists()) {
        if (checkFile(new File(parent, filename), filename + " in " + parent)) {
            return true;
        }
        parent = parent.getParentFile();
    }
    return false;
}