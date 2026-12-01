private void determineDependencies() throws IOException {
    affectedClassMap = new Hashtable();
    classFileInfoMap = new Hashtable();

    File cacheFile = getDependencyCacheFile();
    boolean cacheFileExists = cacheFile != null && cacheFile.exists();
    long cacheLastModified = cacheFileExists
        ? cacheFile.lastModified() : Long.MAX_VALUE;

    Hashtable dependencyMap = loadDependencyMap(
        cacheFile, cacheFileExists);

    boolean cacheDirty = collectDependencies(
        dependencyMap, cacheFileExists, cacheLastModified);

    determineClasspathDependencies(dependencyMap);

    if (cache != null && cacheDirty) {
        writeCachedDependencies(dependencyMap);
    }
}

private File getDependencyCacheFile() {
    if (cache == null) {
        return null;
    }
    return new File(cache, CACHE_FILE_NAME);
}

private Hashtable loadDependencyMap(File cacheFile,
                                    boolean cacheFileExists)
    throws IOException {
    if (cacheFileExists) {
        return readCachedDependencies(cacheFile);
    }
    return new Hashtable();
}

private boolean collectDependencies(Hashtable dependencyMap,
                                    boolean cacheFileExists,
                                    long cacheLastModified)
    throws IOException {
    boolean cacheDirty = false;
    Enumeration classFiles = getClassFiles(destPath).elements();

    while (classFiles.hasMoreElements()) {
        ClassFileInfo info = (ClassFileInfo) classFiles.nextElement();
        registerClassFile(info);

        Vector dependencies = getCachedDependencies(
            info, dependencyMap, cacheFileExists, cacheLastModified);

        if (dependencies == null) {
            dependencies = analyzeDependencies(info);
            dependencyMap.put(info.className, dependencies);
            cacheDirty = true;
        }

        registerAffectedClasses(info, dependencies);
    }

    return cacheDirty;
}

private void registerClassFile(ClassFileInfo info) {
    log("Adding class info for " + info.className, Project.MSG_DEBUG);
    classFileInfoMap.put(info.className, info);
}

private Vector getCachedDependencies(ClassFileInfo info,
                                     Hashtable dependencyMap,
                                     boolean cacheFileExists,
                                     long cacheLastModified) {
    if (!cacheFileExists
        || cacheLastModified <= info.absoluteFile.lastModified()) {
        return null;
    }

    return (Vector) dependencyMap.get(info.className);
}

private Vector analyzeDependencies(ClassFileInfo info) {
    DependencyAnalyzer analyzer = new AntAnalyzer();
    analyzer.addRootClass(info.className);
    analyzer.addClassPath(destPath);
    analyzer.setClosure(false);

    Vector dependencies = new Vector();
    Enumeration dependencyEnum = analyzer.getClassDependencies();

    while (dependencyEnum.hasMoreElements()) {
        Object dependency = dependencyEnum.nextElement();
        dependencies.addElement(dependency);
        log("Class " + info.className + " depends on " + dependency,
            Project.MSG_DEBUG);
    }

    return dependencies;
}

private void registerAffectedClasses(ClassFileInfo info,
                                     Vector dependencies) {
    Enumeration dependencyEnum = dependencies.elements();

    while (dependencyEnum.hasMoreElements()) {
        String dependency = (String) dependencyEnum.nextElement();
        Hashtable affectedClasses =
            (Hashtable) affectedClassMap.get(dependency);

        if (affectedClasses == null) {
            affectedClasses = new Hashtable();
            affectedClassMap.put(dependency, affectedClasses);
        }

        affectedClasses.put(info.className, info);
        log(dependency + " affects " + info.className, Project.MSG_DEBUG);
    }
}

private void determineClasspathDependencies(Hashtable dependencyMap)
    throws IOException {
    classpathDependencies = null;

    Path checkPath = getCheckClassPath();
    if (checkPath == null) {
        log("No classpath to check", Project.MSG_DEBUG);
        return;
    }

    classpathDependencies = new Hashtable();
    AntClassLoader loader = null;

    try {
        loader = getProject().createClassLoader(checkPath);
        collectClasspathDependencies(dependencyMap, loader);
    } finally {
        if (loader != null) {
            loader.cleanup();
        }
    }
}

private void collectClasspathDependencies(Hashtable dependencyMap,
                                          AntClassLoader loader)
    throws IOException {
    Hashtable classpathFileCache = new Hashtable();
    Object nullFileMarker = new Object();
    Enumeration classes = dependencyMap.keys();

    while (classes.hasMoreElements()) {
        String className = (String) classes.nextElement();
        log("Determining classpath dependencies for " + className,
            Project.MSG_DEBUG);

        Vector dependencies =
            (Vector) dependencyMap.get(className);
        Hashtable classpathFiles = new Hashtable();
        classpathDependencies.put(className, classpathFiles);

        collectClasspathDependencies(
            className, dependencies, classpathFiles, loader,
            classpathFileCache, nullFileMarker);
    }
}

private void collectClasspathDependencies(String className,
                                          Vector dependencies,
                                          Hashtable classpathFiles,
                                          AntClassLoader loader,
                                          Hashtable classpathFileCache,
                                          Object nullFileMarker)
    throws IOException {
    Enumeration dependencyEnum = dependencies.elements();

    while (dependencyEnum.hasMoreElements()) {
        String dependency = (String) dependencyEnum.nextElement();
        log("Looking for " + dependency, Project.MSG_DEBUG);

        Object classpathFile = classpathFileCache.get(dependency);
        if (classpathFile == null) {
            classpathFile = findClasspathFile(
                className, dependency, loader, nullFileMarker);
            classpathFileCache.put(dependency, classpathFile);
        }

        addClasspathFile(
            classpathFiles, classpathFile, nullFileMarker);
    }
}

private Object findClasspathFile(String className,
                                 String dependency,
                                 AntClassLoader loader,
                                 Object nullFileMarker)
    throws IOException {
    if (isBaseClassLibraryDependency(dependency)) {
        log("Ignoring base classlib dependency " + dependency,
            Project.MSG_DEBUG);
        return nullFileMarker;
    }

    URL classURL = loader.getResource(
        dependency.replace('.', '/') + ".class");
    log("URL is " + classURL, Project.MSG_DEBUG);

    if (classURL == null) {
        return nullFileMarker;
    }

    File classpathFile = createClasspathFile(classURL);
    log("Class " + className + " depends on " + classpathFile
        + " due to " + dependency, Project.MSG_DEBUG);

    return classpathFile == null ? nullFileMarker : classpathFile;
}

private boolean isBaseClassLibraryDependency(String dependency) {
    return dependency.startsWith("java.")
        || dependency.startsWith("javax.");
}

private File createClasspathFile(URL classURL) throws IOException {
    if ("jar".equals(classURL.getProtocol())) {
        return createJarFile(classURL);
    }

    if ("file".equals(classURL.getProtocol())) {
        return new File(FileUtils.getFileUtils().fromURI(
            classURL.toExternalForm()));
    }

    return null;
}

private File createJarFile(URL classURL) throws IOException {
    String jarFilePath = classURL.getFile();
    int classMarker = jarFilePath.indexOf('!');

    if (classMarker < 0) {
        throw new IOException(
            "Bizarre nested path in jar: protocol: " + jarFilePath);
    }

    jarFilePath = jarFilePath.substring(0, classMarker);
    if (!jarFilePath.startsWith("file:")) {
        throw new IOException(
            "Bizarre nested path in jar: protocol: " + jarFilePath);
    }

    return new File(FileUtils.getFileUtils().fromURI(jarFilePath));
}

private void addClasspathFile(Hashtable classpathFiles,
                              Object classpathFile,
                              Object nullFileMarker) {
    if (classpathFile == nullFileMarker) {
        return;
    }

    File file = (File) classpathFile;
    log("Adding a classpath dependency on " + file,
        Project.MSG_DEBUG);
    classpathFiles.put(file, file);
}