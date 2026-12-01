private void determineDependencies() throws IOException {
    initializeDependencyMaps();
    Hashtable dependencyMap = loadDependencyCache();
    processClassFiles(dependencyMap);
    determineClasspathDependencies(dependencyMap);
    writeDependencyCacheIfDirty(dependencyMap);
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

private void processClassFiles(Hashtable dependencyMap) throws IOException {
    Enumeration classFiles = getClassFiles(destPath).elements();
    while (classFiles.hasMoreElements()) {
        ClassFileInfo info = (ClassFileInfo) classFiles.nextElement();
        log("Adding class info for " + info.className, Project.MSG_DEBUG);
        classFileInfoMap.put(info.className, info);
        Vector dependencyList = getDependencyList(info, dependencyMap);
        updateAffectedClassMap(info, dependencyList);
    }
}

private Vector getDependencyList(ClassFileInfo info, Hashtable dependencyMap) throws IOException {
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

private Vector analyzeDependencies(ClassFileInfo info) throws IOException {
    DependencyAnalyzer analyzer = new AntAnalyzer();
    analyzer.addRootClass(info.className);
    analyzer.addClassPath(destPath);
    analyzer.setClosure(false);
    Vector dependencyList = new Vector();
    Enumeration dependencies = analyzer.getClassDependencies();
    while (dependencies.hasMoreElements()) {
        String dependency = (String) dependencies.nextElement();
        dependencyList.addElement(dependency);
        log("Class " + info.className + " depends on " + dependency, Project.MSG_DEBUG);
    }
    return dependencyList;
}

private void updateAffectedClassMap(ClassFileInfo info, Vector dependencyList) {
    Enumeration dependencies = dependencyList.elements();
    while (dependencies.hasMoreElements()) {
        String dependentClass = (String) dependencies.nextElement();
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
    classpathDependencies = new Hashtable();
    Path checkPath = getCheckClassPath();
    if (checkPath == null) {
        log("No classpath to check", Project.MSG_DEBUG);
        return;
    }
    AntClassLoader loader = null;
    try {
        loader = getProject().createClassLoader(checkPath);
        Hashtable classpathFileCache = new Hashtable();
        Object nullFileMarker = new Object();
        for (Enumeration keys = dependencyMap.keys(); keys.hasMoreElements();) {
            String className = (String) keys.nextElement();
            log("Determining classpath dependencies for " + className, Project.MSG_DEBUG);
            Vector dependencyList = (Vector) dependencyMap.get(className);
            Hashtable dependencies = new Hashtable();
            classpathDependencies.put(className, dependencies);
            resolveClasspathDependencies(loader, dependencyList, dependencies, classpathFileCache, nullFileMarker);
        }
    } finally {
        if (loader != null) {
            loader.cleanup();
        }
    }
}

private void resolveClasspathDependencies(AntClassLoader loader, Vector dependencyList, Hashtable dependencies,
                                           Hashtable classpathFileCache, Object nullFileMarker) throws IOException {
    Enumeration dependenciesEnum = dependencyList.elements();
    while (dependenciesEnum.hasMoreElements()) {
        String dependency = (String) dependenciesEnum.nextElement();
        log("Looking for " + dependency, Project.MSG_DEBUG);
        Object classpathFileObject = resolveClasspathFile(loader, dependency, classpathFileCache, nullFileMarker);
        if (classpathFileObject != nullFileMarker) {
            File jarFile = (File) classpathFileObject;
            log("Adding a classpath dependency on " + jarFile, Project.MSG_DEBUG);
            dependencies.put(jarFile, jarFile);
        }
    }
}

private Object resolveClasspathFile(AntClassLoader loader, String dependency, Hashtable classpathFileCache,
                                    Object nullFileMarker) throws IOException {
    Object classpathFileObject = classpathFileCache.get(dependency);
    if (classpathFileObject == null) {
        classpathFileObject = nullFileMarker;
        if (!dependency.startsWith("java.") && !dependency.startsWith("javax.")) {
            URL classURL = loader.getResource(dependency.replace('.', '/') + ".class");
            log("URL is " + classURL, Project.MSG_DEBUG);
            if (classURL != null) {
                classpathFileObject = resolveFileFromURL(classURL);
            }
        } else {
            log("Ignoring base classlib dependency " + dependency, Project.MSG_DEBUG);
        }
        classpathFileCache.put(dependency, classpathFileObject);
    }
    return classpathFileObject;
}

private Object resolveFileFromURL(URL classURL) throws IOException {
    if (classURL.getProtocol().equals("jar")) {
        String jarFilePath = classURL.getFile();
        int classMarker = jarFilePath.indexOf('!');
        jarFilePath = jarFilePath.substring(0, classMarker);
        if (jarFilePath.startsWith("file:")) {
            return new File(FileUtils.getFileUtils().fromURI(jarFilePath));
        } else {
            throw new IOException("Bizarre nested path in jar: protocol: " + jarFilePath);
        }
    } else if (classURL.getProtocol().equals("file")) {
        return new File(FileUtils.getFileUtils().fromURI(classURL.toExternalForm()));
    }
    return null;
}

private void writeDependencyCacheIfDirty(Hashtable dependencyMap) throws IOException {
    if (cache != null) {
        writeCachedDependencies(dependencyMap);
    }
}