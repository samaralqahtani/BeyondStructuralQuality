private void determineDependencies() throws IOException {
    affectedClassMap = new Hashtable();
    classFileInfoMap = new Hashtable();

    File cacheFile = getDependencyCacheFile();
    Hashtable dependencyMap = loadDependencyMap(cacheFile);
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

private Hashtable loadDependencyMap(File cacheFile) throws IOException {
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
        addClassFileInfo(info);

        Vector dependencyList =
            getCachedDependencyList(info, dependencyMap, cacheFile);

        if (dependencyList == null) {
            dependencyList = analyzeDependencies(info);
            dependencyMap.put(info.className, dependencyList);
            cacheDirty = true;
        }

        registerAffectedClasses(info, dependencyList);
    }

    return cacheDirty;
}

private void addClassFileInfo(ClassFileInfo info) {
    log("Adding class info for " + info.className, Project.MSG_DEBUG);
    classFileInfoMap.put(info.className, info);
}

private Vector getCachedDependencyList(ClassFileInfo info,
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

    Vector dependencyList = new Vector();
    Enumeration dependencies = analyzer.getClassDependencies();

    while (dependencies.hasMoreElements()) {
        Object dependency = dependencies.nextElement();
        dependencyList.addElement(dependency);
        log("Class " + info.className + " depends on " + dependency,
            Project.MSG_DEBUG);
    }

    return dependencyList;
}

private void registerAffectedClasses(ClassFileInfo info,
                                     Vector dependencyList) {
    Enumeration dependencies = dependencyList.elements();

    while (dependencies.hasMoreElements()) {
        String dependentClass = (String) dependencies.nextElement();
        Hashtable affectedClasses =
            (Hashtable) affectedClassMap.get(dependentClass);

        if (affectedClasses == null) {
            affectedClasses = new Hashtable();
            affectedClassMap.put(dependentClass, affectedClasses);
        }

        affectedClasses.put(info.className, info);
        log(dependentClass + " affects " + info.className,
            Project.MSG_DEBUG);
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

        Vector dependencyList = (Vector) dependencyMap.get(className);
        Hashtable dependencies = new Hashtable();
        classpathDependencies.put(className, dependencies);

        addClasspathDependencies(className, dependencyList, dependencies,
                                 classpathFileCache, nullFileMarker, loader);
    }
}

private void addClasspathDependencies(String className,
                                      Vector dependencyList,
                                      Hashtable dependencies,
                                      Hashtable classpathFileCache,
                                      Object nullFileMarker,
                                      AntClassLoader loader)
    throws IOException {
    Enumeration dependencyNames = dependencyList.elements();

    while (dependencyNames.hasMoreElements()) {
        String dependency = (String) dependencyNames.nextElement();
        Object classpathFile = classpathFileCache.get(dependency);

        if (classpathFile == null) {
            classpathFile = findClasspathFile(className, dependency,
                                              nullFileMarker, loader);
            classpathFileCache.put(dependency, classpathFile);
        }

        if (classpathFile != nullFileMarker) {
            File file = (File) classpathFile;
            log("Adding a classpath dependency on " + file,
                Project.MSG_DEBUG);
            dependencies.put(file, file);
        }
    }
}

private Object findClasspathFile(String className,
                                 String dependency,
                                 Object nullFileMarker,
                                 AntClassLoader loader)
    throws IOException {
    log("Looking for " + dependency, Project.MSG_DEBUG);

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