private void determineDependencies() throws IOException {
    affectedClassMap = new Hashtable();
    classFileInfoMap = new Hashtable();

    DependencyCache dependencyCache = loadDependencyCache();
    boolean cacheDirty = collectClassDependencies(dependencyCache);

    determineClasspathDependencies(dependencyCache.dependencies);

    if (cache != null && cacheDirty) {
        writeCachedDependencies(dependencyCache.dependencies);
    }
}

private DependencyCache loadDependencyCache() throws IOException {
    DependencyCache dependencyCache = new DependencyCache();

    if (cache == null) {
        return dependencyCache;
    }

    File cacheFile = new File(cache, CACHE_FILE_NAME);
    dependencyCache.exists = cacheFile.exists();
    dependencyCache.lastModified = cacheFile.lastModified();

    if (dependencyCache.exists) {
        dependencyCache.dependencies = readCachedDependencies(cacheFile);
    }

    return dependencyCache;
}

private boolean collectClassDependencies(DependencyCache dependencyCache)
    throws IOException {
    boolean cacheDirty = false;
    Enumeration classFiles = getClassFiles(destPath).elements();

    while (classFiles.hasMoreElements()) {
        ClassFileInfo info = (ClassFileInfo) classFiles.nextElement();
        registerClassFile(info);

        Vector dependencies = getCachedDependencies(info, dependencyCache);
        if (dependencies == null) {
            dependencies = analyzeDependencies(info);
            dependencyCache.dependencies.put(info.className, dependencies);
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
                                     DependencyCache dependencyCache) {
    if (cache == null
        || !dependencyCache.exists
        || dependencyCache.lastModified <= info.absoluteFile.lastModified()) {
        return null;
    }

    return (Vector) dependencyCache.dependencies.get(info.className);
}

private Vector analyzeDependencies(ClassFileInfo info) throws IOException {
    DependencyAnalyzer analyzer = new AntAnalyzer();
    analyzer.addRootClass(info.className);
    analyzer.addClassPath(destPath);
    analyzer.setClosure(false);

    Vector dependencies = new Vector();
    Enumeration dependencyEnumeration = analyzer.getClassDependencies();

    while (dependencyEnumeration.hasMoreElements()) {
        Object dependency = dependencyEnumeration.nextElement();
        dependencies.addElement(dependency);
        log("Class " + info.className + " depends on " + dependency,
            Project.MSG_DEBUG);
    }

    return dependencies;
}

private void registerAffectedClasses(ClassFileInfo info, Vector dependencies) {
    Enumeration dependencyEnumeration = dependencies.elements();

    while (dependencyEnumeration.hasMoreElements()) {
        String dependency = (String) dependencyEnumeration.nextElement();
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
    Enumeration classNames = dependencyMap.keys();

    while (classNames.hasMoreElements()) {
        String className = (String) classNames.nextElement();
        Vector dependencies = (Vector) dependencyMap.get(className);
        Hashtable classFiles = new Hashtable();

        log("Determining classpath dependencies for " + className,
            Project.MSG_DEBUG);
        classpathDependencies.put(className, classFiles);

        collectClasspathDependencies(className, dependencies, classFiles,
                                     classpathFileCache, nullFileMarker,
                                     loader);
    }
}

private void collectClasspathDependencies(String className,
                                          Vector dependencies,
                                          Hashtable classFiles,
                                          Hashtable classpathFileCache,
                                          Object nullFileMarker,
                                          AntClassLoader loader)
    throws IOException {
    Enumeration dependencyEnumeration = dependencies.elements();

    while (dependencyEnumeration.hasMoreElements()) {
        String dependency = (String) dependencyEnumeration.nextElement();
        Object classpathFile = classpathFileCache.get(dependency);

        log("Looking for " + dependency, Project.MSG_DEBUG);

        if (classpathFile == null) {
            classpathFile = resolveClasspathFile(className, dependency, loader);
            if (classpathFile == null) {
                classpathFile = nullFileMarker;
            }
            classpathFileCache.put(dependency, classpathFile);
        }

        if (classpathFile != nullFileMarker) {
            File file = (File) classpathFile;
            log("Adding a classpath dependency on " + file,
                Project.MSG_DEBUG);
            classFiles.put(file, file);
        }
    }
}

private File resolveClasspathFile(String className, String dependency,
                                  AntClassLoader loader)
    throws IOException {
    if (isBaseClassLibraryDependency(dependency)) {
        log("Ignoring base classlib dependency " + dependency,
            Project.MSG_DEBUG);
        return null;
    }

    URL classUrl =
        loader.getResource(dependency.replace('.', '/') + ".class");
    log("URL is " + classUrl, Project.MSG_DEBUG);

    if (classUrl == null) {
        return null;
    }

    File classpathFile = createClasspathFile(classUrl);
    log("Class " + className + " depends on " + classpathFile
        + " due to " + dependency, Project.MSG_DEBUG);
    return classpathFile;
}

private boolean isBaseClassLibraryDependency(String dependency) {
    return dependency.startsWith("java.")
        || dependency.startsWith("javax.");
}

private File createClasspathFile(URL classUrl) throws IOException {
    String protocol = classUrl.getProtocol();

    if ("jar".equals(protocol)) {
        return createJarFile(classUrl);
    }

    if ("file".equals(protocol)) {
        return new File(FileUtils.getFileUtils().fromURI(
            classUrl.toExternalForm()));
    }

    return null;
}

private File createJarFile(URL classUrl) throws IOException {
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

private static class DependencyCache {
    private Hashtable dependencies = new Hashtable();
    private boolean exists;
    private long lastModified = Long.MAX_VALUE;
}