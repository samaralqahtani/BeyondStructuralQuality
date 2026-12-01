private void determineDependencies() throws IOException {
    initializeDependencyMaps();

    Hashtable dependencyMap = loadDependencyCache();
    Vector classFiles = getClassFiles(destPath);

    processClassFiles(dependencyMap, classFiles);

    determineClasspathDependencies(dependencyMap);

    if (cache != null && isCacheDirty(dependencyMap)) {
        writeCachedDependencies(dependencyMap);
    }
}

private void initializeDependencyMaps() {
    affectedClassMap = new Hashtable();
    classFileInfoMap = new Hashtable();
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

private void processClassFiles(Hashtable dependencyMap, Vector classFiles) throws IOException {
    Enumeration classfileEnum = classFiles.elements();
    while (classfileEnum.hasMoreElements()) {
        ClassFileInfo info = (ClassFileInfo) classfileEnum.nextElement();
        log("Adding class info for " + info.className, Project.MSG_DEBUG);
        classFileInfoMap.put(info.className, info);

        Vector dependencyList = getDependencyList(dependencyMap, info);
        updateAffectedClassMap(info, dependencyList);
    }
}

private Vector getDependencyList(Hashtable dependencyMap, ClassFileInfo info) throws IOException {
    Vector dependencyList = null;
    if (cache != null && isCacheValid(info)) {
        dependencyList = (Vector) dependencyMap.get(info.className);
    }

    if (dependencyList == null) {
        dependencyList = analyzeDependencies(info);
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

private void updateAffectedClassMap(ClassFileInfo info, Vector dependencyList) {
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

            processClasspathDependencies(loader, classpathFileCache, nullFileMarker, dependencyList, dependencies);
        }
    } finally {
        if (loader != null) {
            loader.cleanup();
        }
    }
}

private void processClasspathDependencies(AntClassLoader loader, Hashtable classpathFileCache, Object nullFileMarker,
                                          Vector dependencyList, Hashtable dependencies) throws IOException {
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
        classpathFileObject = nullFileMarker;

        if (!dependency.startsWith("java.") && !dependency.startsWith("javax.")) {
            URL classURL = loader.getResource(dependency.replace('.', '/') + ".class");
            log("URL is " + classURL, Project.MSG_DEBUG);

            if (classURL != null) {
                classpathFileObject = resolveClasspathFile(classURL);
            }
        } else {
            log("Ignoring base classlib dependency " + dependency, Project.MSG_DEBUG);
        }
        classpathFileCache.put(dependency, classpathFileObject);
    }
    return classpathFileObject;
}

private Object resolveClasspathFile(URL classURL) throws IOException {
    if (classURL.getProtocol().equals("jar")) {
        return resolveJarFile(classURL);
    } else if (classURL.getProtocol().equals("file")) {
        return new File(FileUtils.getFileUtils().fromURI(classURL.toExternalForm()));
    }
    return null;
}

private File resolveJarFile(URL classURL) throws IOException {
    String jarFilePath = classURL.getFile();
    int classMarker = jarFilePath.indexOf('!');
    jarFilePath = jarFilePath.substring(0, classMarker);
    if (jarFilePath.startsWith("file:")) {
        return new File(FileUtils.getFileUtils().fromURI(jarFilePath));
    } else {
        throw new IOException("Bizarre nested path in jar: protocol: " + jarFilePath);
    }
}

private boolean isCacheDirty(Hashtable dependencyMap) {
    return !dependencyMap.isEmpty();
}