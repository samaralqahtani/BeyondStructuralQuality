private void determineDependencies() throws IOException {
    initializeDependencyMaps();
    Hashtable dependencyMap = loadDependencyCache();

    processClassFiles(dependencyMap);

    if (cache != null && cacheDirty) {
        writeCachedDependencies(dependencyMap);
    }
}

private void initializeDependencyMaps() {
    affectedClassMap = new Hashtable();
    classFileInfoMap = new Hashtable();
    cacheDirty = false;
}

private Hashtable loadDependencyCache() throws IOException {
    Hashtable dependencyMap = new Hashtable();
    if (cache != null) {
        File cacheFile = new File(cache, CACHE_FILE_NAME);
        if (cacheFile.exists()) {
            dependencyMap = readCachedDependencies(cacheFile);
        }
    }
    return dependencyMap;
}

private void processClassFiles(Hashtable dependencyMap) throws IOException {
    Enumeration classfileEnum = getClassFiles(destPath).elements();
    while (classfileEnum.hasMoreElements()) {
        ClassFileInfo info = (ClassFileInfo) classfileEnum.nextElement();
        log("Adding class info for " + info.className, Project.MSG_DEBUG);
        classFileInfoMap.put(info.className, info);

        Vector dependencyList = getDependencyList(info, dependencyMap);

        updateAffectedClasses(info, dependencyList);
    }

    determineClasspathDependencies(dependencyMap);
}

private Vector getDependencyList(ClassFileInfo info, Hashtable dependencyMap) throws IOException {
    Vector dependencyList = null;

    if (cache != null && isCacheValid(info)) {
        dependencyList = (Vector) dependencyMap.get(info.className);
    }

    if (dependencyList == null) {
        dependencyList = analyzeDependencies(info);
        cacheDirty = true;
        dependencyMap.put(info.className, dependencyList);
    }

    return dependencyList;
}

private boolean isCacheValid(ClassFileInfo info) {
    File cacheFile = new File(cache, CACHE_FILE_NAME);
    return cacheFile.exists() && cacheFile.lastModified() > info.absoluteFile.lastModified();
}

private Vector analyzeDependencies(ClassFileInfo info) {
    DependencyAnalyzer analyzer = new AntAnalyzer();
    analyzer.addRootClass(info.className);
    analyzer.addClassPath(destPath);
    analyzer.setClosure(false);

    Vector dependencyList = new Vector();
    Enumeration depEnum = analyzer.getClassDependencies();
    while (depEnum.hasMoreElements()) {
        String dependency = (String) depEnum.nextElement();
        dependencyList.addElement(dependency);
        log("Class " + info.className + " depends on " + dependency, Project.MSG_DEBUG);
    }
    return dependencyList;
}

private void updateAffectedClasses(ClassFileInfo info, Vector dependencyList) {
    Enumeration depEnum = dependencyList.elements();
    while (depEnum.hasMoreElements()) {
        String dependentClass = (String) depEnum.nextElement();

        Hashtable affectedClasses = (Hashtable) affectedClassMap.get(dependentClass);
        if (affectedClasses == null) {
            affectedClasses = new Hashtable();
            affectedClassMap.put(dependentClass, affectedClasses);
        }

        affectedClasses.put(info.className, info);
        log(dependentClass + " affects " + info.className, Project.MSG_DEBUG);
    }
}

private void determineClasspathDependencies(Hashtable dependencyMap) throws IOException {
    classpathDependencies = null;
    Path checkPath = getCheckClassPath();
    if (checkPath != null) {
        classpathDependencies = new Hashtable();
        analyzeClasspathDependencies(dependencyMap, checkPath);
    } else {
        log("No classpath to check", Project.MSG_DEBUG);
    }
}

private void analyzeClasspathDependencies(Hashtable dependencyMap, Path checkPath) throws IOException {
    AntClassLoader loader = null;
    try {
        loader = getProject().createClassLoader(checkPath);
        Hashtable classpathFileCache = new Hashtable();
        Object nullFileMarker = new Object();

        for (Enumeration e = dependencyMap.keys(); e.hasMoreElements();) {
            String className = (String) e.nextElement();
            log("Determining classpath dependencies for " + className, Project.MSG_DEBUG);
            Vector dependencyList = (Vector) dependencyMap.get(className);
            Hashtable dependencies = new Hashtable();
            classpathDependencies.put(className, dependencies);

            processDependencyList(loader, classpathFileCache, nullFileMarker, dependencyList, dependencies, className);
        }
    } finally {
        if (loader != null) {
            loader.cleanup();
        }
    }
}

private void processDependencyList(AntClassLoader loader, Hashtable classpathFileCache, Object nullFileMarker,
                                   Vector dependencyList, Hashtable dependencies, String className) throws IOException {
    Enumeration e2 = dependencyList.elements();
    while (e2.hasMoreElements()) {
        String dependency = (String) e2.nextElement();
        log("Looking for " + dependency, Project.MSG_DEBUG);

        Object classpathFileObject = getClasspathFileObject(loader, classpathFileCache, nullFileMarker, dependency);
        if (classpathFileObject != nullFileMarker) {
            File jarFile = (File) classpathFileObject;
            log("Adding a classpath dependency on " + jarFile, Project.MSG_DEBUG);
            dependencies.put(jarFile, jarFile);
        }
    }
}

private Object getClasspathFileObject(AntClassLoader loader, Hashtable classpathFileCache, Object nullFileMarker,
                                      String dependency) throws IOException {
    Object classpathFileObject = classpathFileCache.get(dependency);
    if (classpathFileObject == null) {
        classpathFileObject = resolveClasspathFile(loader, dependency, nullFileMarker);
        classpathFileCache.put(dependency, classpathFileObject);
    }
    return classpathFileObject;
}

private Object resolveClasspathFile(AntClassLoader loader, String dependency, Object nullFileMarker) throws IOException {
    if (dependency.startsWith("java.") || dependency.startsWith("javax.")) {
        log("Ignoring base classlib dependency " + dependency, Project.MSG_DEBUG);
        return nullFileMarker;
    }

    URL classURL = loader.getResource(dependency.replace('.', '/') + ".class");
    log("URL is " + classURL, Project.MSG_DEBUG);
    if (classURL != null) {
        return resolveClasspathFileFromURL(classURL);
    }
    return nullFileMarker;
}

private Object resolveClasspathFileFromURL(URL classURL) throws IOException {
    if (classURL.getProtocol().equals("jar")) {
        String jarFilePath = extractJarFilePath(classURL);
        return new File(FileUtils.getFileUtils().fromURI(jarFilePath));
    } else if (classURL.getProtocol().equals("file")) {
        return new File(FileUtils.getFileUtils().fromURI(classURL.toExternalForm()));
    }
    return null;
}

private String extractJarFilePath(URL classURL) throws IOException {
    String jarFilePath = classURL.getFile();
    int classMarker = jarFilePath.indexOf('!');
    jarFilePath = jarFilePath.substring(0, classMarker);
    if (jarFilePath.startsWith("file:")) {
        return jarFilePath;
    }
    throw new IOException("Bizarre nested path in jar: protocol: " + jarFilePath);
}