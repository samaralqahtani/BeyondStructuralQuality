private void determineDependencies() throws IOException {
    affectedClassMap = new Hashtable();
    classFileInfoMap = new Hashtable();

    File cacheFile = getDependencyCacheFile();
    Hashtable dependencyMap = loadDependencyCache(cacheFile);
    boolean cacheDirty = collectClassDependencies(dependencyMap, cacheFile);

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

private Hashtable loadDependencyCache(File cacheFile) throws IOException {
    if (cacheFile != null && cacheFile.exists()) {
        return readCachedDependencies(cacheFile);
    }
    return new Hashtable();
}

private boolean collectClassDependencies(Hashtable dependencyMap,
                                         File cacheFile)
    throws IOException {
    boolean cacheDirty = false;
    Enumeration classFiles = getClassFiles(destPath).elements();

    while (classFiles.hasMoreElements()) {
        ClassFileInfo info = (ClassFileInfo) classFiles.nextElement();
        registerClassFile(info);

        Vector dependencies =
            getCachedDependencies(info, dependencyMap, cacheFile);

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
                                     File cacheFile) {
    if (cacheFile == null
        || !cacheFile.exists()
        || cacheFile.lastModified() <= info.absoluteFile.lastModified()) {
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
    Enumeration dependencyEnumeration = analyzer.getClassDependencies();

    while (dependencyEnumeration.hasMoreElements()) {
        Object dependency = dependencyEnumeration.nextElement();
        dependencies.addElement(dependency);
        log("Class " + info.className + " depends on " + dependency,
            Project.MSG_DEBUG);
    }

    return dependencies;
}

private void registerAffectedClasses(ClassFileInfo info,
                                     Vector dependencies) {
    Enumeration dependencyEnumeration = dependencies.elements();

    while (dependencyEnumeration.hasMoreElements()) {
        String dependency =
            (String) dependencyEnumeration.nextElement();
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
        log("Determining classpath dependencies for " + className,
            Project.MSG_DEBUG);

        Hashtable dependencies = new Hashtable();
        classpathDependencies.put(className, dependencies);

        Vector classDependencies =
            (Vector) dependencyMap.get(className);
        addClasspathDependencies(className, classDependencies, dependencies,
                                 classpathFileCache, nullFileMarker, loader);
    }
}

private void addClasspathDependencies(String className,
                                      Vector classDependencies,
                                      Hashtable dependencies,
                                      Hashtable classpathFileCache,
                                      Object nullFileMarker,
                                      AntClassLoader loader)
    throws IOException {
    Enumeration dependencyEnumeration = classDependencies.elements();

    while (dependencyEnumeration.hasMoreElements()) {
        String dependency =
            (String) dependencyEnumeration.nextElement();
        Object classpathFile =
            getClasspathFile(dependency, className, classpathFileCache,
                             nullFileMarker, loader);

        if (classpathFile != nullFileMarker) {
            File file = (File) classpathFile;
            log("Adding a classpath dependency on " + file,
                Project.MSG_DEBUG);
            dependencies.put(file, file);
        }
    }
}

private Object getClasspathFile(String dependency,
                                String className,
                                Hashtable classpathFileCache,
                                Object nullFileMarker,
                                AntClassLoader loader)
    throws IOException {
    log("Looking for " + dependency, Project.MSG_DEBUG);

    Object classpathFile = classpathFileCache.get(dependency);
    if (classpathFile != null) {
        return classpathFile;
    }

    classpathFile = findClasspathFile(dependency, className, nullFileMarker,
                                      loader);
    classpathFileCache.put(dependency, classpathFile);
    return classpathFile;
}

private Object findClasspathFile(String dependency,
                                 String className,
                                 Object nullFileMarker,
                                 AntClassLoader loader)
    throws IOException {
    if (isBaseClassLibraryDependency(dependency)) {
        log("Ignoring base classlib dependency " + dependency,
            Project.MSG_DEBUG);
        return nullFileMarker;
    }

    URL classURL =
        loader.getResource(dependency.replace('.', '/') + ".class");
    log("URL is " + classURL, Project.MSG_DEBUG);

    if (classURL == null) {
        return nullFileMarker;
    }

    Object classpathFile = getClasspathFile(classURL, nullFileMarker);
    log("Class " + className + " depends on " + classpathFile
        + " due to " + dependency, Project.MSG_DEBUG);
    return classpathFile;
}

private boolean isBaseClassLibraryDependency(String dependency) {
    return dependency.startsWith("java.")
        || dependency.startsWith("javax.");
}

private Object getClasspathFile(URL classURL, Object nullFileMarker)
    throws IOException {
    String protocol = classURL.getProtocol();

    if ("jar".equals(protocol)) {
        return getJarFile(classURL);
    }

    if ("file".equals(protocol)) {
        return new File(FileUtils.getFileUtils()
                        .fromURI(classURL.toExternalForm()));
    }

    return nullFileMarker;
}

private File getJarFile(URL classURL) throws IOException {
    String jarFilePath = classURL.getFile();
    int classMarker = jarFilePath.indexOf('!');
    jarFilePath = jarFilePath.substring(0, classMarker);

    if (!jarFilePath.startsWith("file:")) {
        throw new IOException("Bizarre nested path in jar: protocol: "
                              + jarFilePath);
    }

    return new File(FileUtils.getFileUtils().fromURI(jarFilePath));
}