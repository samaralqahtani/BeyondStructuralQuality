private void determineDependencies() throws IOException {
    affectedClassMap = new Hashtable();
    classFileInfoMap = new Hashtable();

    File cacheFile = getDependencyCacheFile();
    boolean cacheFileExists = cacheFile != null && cacheFile.exists();
    long cacheLastModified = cacheFileExists
        ? cacheFile.lastModified()
        : Long.MAX_VALUE;

    Hashtable dependencyMap = loadDependencyMap(cacheFile, cacheFileExists);
    boolean cacheDirty = collectClassDependencies(
        dependencyMap, cacheFileExists, cacheLastModified);

    determineClasspathDependencies(dependencyMap);

    if (cache != null && cacheDirty) {
        writeCachedDependencies(dependencyMap);
    }
}

private File getDependencyCacheFile() {
    return cache == null ? null : new File(cache, CACHE_FILE_NAME);
}

private Hashtable loadDependencyMap(File cacheFile, boolean cacheFileExists)
    throws IOException {
    if (cacheFileExists) {
        return readCachedDependencies(cacheFile);
    }
    return new Hashtable();
}

private boolean collectClassDependencies(Hashtable dependencyMap,
                                         boolean cacheFileExists,
                                         long cacheLastModified)
    throws IOException {
    boolean cacheDirty = false;
    Enumeration classFiles = getClassFiles(destPath).elements();

    while (classFiles.hasMoreElements()) {
        ClassFileInfo info = (ClassFileInfo) classFiles.nextElement();
        registerClassInfo(info);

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

private void registerClassInfo(ClassFileInfo info) {
    log("Adding class info for " + info.className, Project.MSG_DEBUG);
    classFileInfoMap.put(info.className, info);
}

private Vector getCachedDependencies(ClassFileInfo info,
                                     Hashtable dependencyMap,
                                     boolean cacheFileExists,
                                     long cacheLastModified) {
    if (cache == null
        || !cacheFileExists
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
    Enumeration analyzedDependencies = analyzer.getClassDependencies();

    while (analyzedDependencies.hasMoreElements()) {
        Object dependency = analyzedDependencies.nextElement();
        dependencies.addElement(dependency);
        log("Class " + info.className + " depends on " + dependency,
            Project.MSG_DEBUG);
    }

    return dependencies;
}

private void registerAffectedClasses(ClassFileInfo info, Vector dependencies) {
    Enumeration dependencyNames = dependencies.elements();

    while (dependencyNames.hasMoreElements()) {
        String dependencyName = (String) dependencyNames.nextElement();
        Hashtable affectedClasses = getAffectedClasses(dependencyName);

        affectedClasses.put(info.className, info);
        log(dependencyName + " affects " + info.className, Project.MSG_DEBUG);
    }
}

private Hashtable getAffectedClasses(String className) {
    Hashtable affectedClasses =
        (Hashtable) affectedClassMap.get(className);

    if (affectedClasses == null) {
        affectedClasses = new Hashtable();
        affectedClassMap.put(className, affectedClasses);
    }

    return affectedClasses;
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
    Enumeration classNames = dependencyMap.keys();

    while (classNames.hasMoreElements()) {
        String className = (String) classNames.nextElement();
        Vector dependencies = (Vector) dependencyMap.get(className);

        log("Determining classpath dependencies for " + className,
            Project.MSG_DEBUG);

        Hashtable classpathFiles = new Hashtable();
        classpathDependencies.put(className, classpathFiles);

        collectClasspathDependencies(
            className,
            dependencies,
            classpathFiles,
            classpathFileCache,
            nullFileMarker,
            loader);
    }
}

private void collectClasspathDependencies(String className,
                                          Vector dependencies,
                                          Hashtable classpathFiles,
                                          Hashtable classpathFileCache,
                                          Object nullFileMarker,
                                          AntClassLoader loader)
    throws IOException {
    Enumeration dependencyNames = dependencies.elements();

    while (dependencyNames.hasMoreElements()) {
        String dependency = (String) dependencyNames.nextElement();
        Object classpathFile = classpathFileCache.get(dependency);

        log("Looking for " + dependency, Project.MSG_DEBUG);

        if (classpathFile == null) {
            classpathFile = locateClasspathFile(
                className, dependency, nullFileMarker, loader);
            classpathFileCache.put(dependency, classpathFile);
        }

        if (classpathFile != nullFileMarker) {
            addClasspathDependency(classpathFiles, (File) classpathFile);
        }
    }
}

private Object locateClasspathFile(String className,
                                   String dependency,
                                   Object nullFileMarker,
                                   AntClassLoader loader)
    throws IOException {
    if (isBaseClassLibraryDependency(dependency)) {
        log("Ignoring base classlib dependency " + dependency,
            Project.MSG_DEBUG);
        return nullFileMarker;
    }

    URL classUrl = loader.getResource(
        dependency.replace('.', '/') + ".class");
    log("URL is " + classUrl, Project.MSG_DEBUG);

    if (classUrl == null) {
        return nullFileMarker;
    }

    File classpathFile = toClasspathFile(classUrl);
    log("Class " + className + " depends on " + classpathFile
        + " due to " + dependency, Project.MSG_DEBUG);

    return classpathFile == null ? nullFileMarker : classpathFile;
}

private boolean isBaseClassLibraryDependency(String dependency) {
    return dependency.startsWith("java.")
        || dependency.startsWith("javax.");
}

private File toClasspathFile(URL classUrl) throws IOException {
    if ("jar".equals(classUrl.getProtocol())) {
        return getJarFile(classUrl);
    }

    if ("file".equals(classUrl.getProtocol())) {
        return new File(
            FileUtils.getFileUtils().fromURI(classUrl.toExternalForm()));
    }

    return null;
}

private File getJarFile(URL classUrl) throws IOException {
    String jarFilePath = classUrl.getFile();
    int classMarker = jarFilePath.indexOf('!');

    if (classMarker < 0) {
        throw new IOException("Invalid jar URL: " + classUrl);
    }

    jarFilePath = jarFilePath.substring(0, classMarker);
    if (!jarFilePath.startsWith("file:")) {
        throw new IOException(
            "Bizarre nested path in jar: protocol: " + jarFilePath);
    }

    return new File(FileUtils.getFileUtils().fromURI(jarFilePath));
}

private void addClasspathDependency(Hashtable classpathFiles, File file) {
    log("Adding a classpath dependency on " + file, Project.MSG_DEBUG);
    classpathFiles.put(file, file);
}