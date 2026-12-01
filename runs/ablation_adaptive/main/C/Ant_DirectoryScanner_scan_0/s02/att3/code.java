private void handleSymlinks() {
    if (basedir != null && !followSymlinks) {
        try {
            if (SYMLINK_UTILS.isSymbolicLink(basedir)) {
                notFollowedSymlinks.add(basedir.getAbsolutePath());
                basedir = null;
            }
        } catch (IOException e) {
            // Handle the exception appropriately
            // For example, you can log the error or rethrow it as a RuntimeException
            throw new RuntimeException("Error checking symbolic link: " + e.getMessage(), e);
        }
    }
}