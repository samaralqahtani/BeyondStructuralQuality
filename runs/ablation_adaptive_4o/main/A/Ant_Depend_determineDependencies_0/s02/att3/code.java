private void determineDependencies() throws IOException {
    initializeDependencyMaps();

    Hashtable<String, Vector<String>> dependencyMap = loadDependencyCache();
    processClassFiles(dependencyMap);

    classpathDependencies = null;
    Path checkPath = getCheckClassPath();
    if (checkPath != null) {
        determineClasspathDependencies(dependencyMap, checkPath);
    } else {
        log("No classpath to check", Project.MSG_DEBUG);
    }

    if (cache != null && cacheDirty) {
        writeCachedDependencies(dependencyMap);
    }
}

private void initializeDependencyMaps() {
    affectedClassMap = new Hashtable<>();
    classFileInfoMap = new Hashtable<>();
    cacheDirty = false;
}

private Hashtable<String, Vector<String>> loadDependencyCache() throws IOException {
    Hashtable<String, Vector<String>> dependencyMap = new Hashtable<>();
    if (cache != null) {
        File cacheFile = new File(cache, CACHE_FILE_NAME);
        if (cacheFile.exists()) {
            dependencyMap = readCachedDependencies(cacheFile);
        }
    }
    return dependencyMap;
}

private void processClassFiles(Hashtable<String, Vector<String>> dependencyMap) throws IOException {
    Enumeration<ClassFileInfo> classfileEnum = getClassFiles(destPath).elements();
    while (classfileEnum.hasMoreElements()) {
        ClassFileInfo info = classfileEnum.nextElement();
        log("Adding class info for " + info.className, Project.MSG_DEBUG);
        classFileInfoMap.put(info.className, info);

        Vector<String> dependencyList = getDependencyList(info, dependencyMap);
        updateAffectedClassMap(info, dependencyList);
    }
}

private Vector<String> getDependencyList(ClassFileInfo info, Hashtable<String, Vector<String>> dependencyMap) throws IOException {
    Vector<String> dependencyList = null;

    if (cache != null && isCacheValid(info)) {
        dependencyList = dependencyMap.get(info.className);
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

private Vector<String> analyzeDependencies(ClassFileInfo info) throws IOException {
    DependencyAnalyzer analyzer = new AntAnalyzer();
    analyzer.addRootClass(info.className);
    analyzer.addClassPath(destPath);
    analyzer.setClosure(false);

    Vector<String> dependencyList = new Vector<>();
    Enumeration<String> depEnum = analyzer.getClassDependencies();
    while (depEnum.hasMoreElements()) {
        String dependency = depEnum.nextElement();
        dependencyList.add(dependency);
        log("Class " + info.className + " depends on " + dependency, Project.MSG_DEBUG);
    }
    return dependencyList;
}

private void updateAffectedClassMap(ClassFileInfo info, Vector<String> dependencyList) {
    for (String dependentClass : dependencyList) {
        Hashtable<String, ClassFileInfo> affectedClasses = affectedClassMap.computeIfAbsent(dependentClass, k -> new Hashtable<>());
        affectedClasses.put(info.className, info);
        log(dependentClass + " affects " + info.className, Project.MSG_DEBUG);
    }
}

private void determineClasspathDependencies(Hashtable<String, Vector<String>> dependencyMap, Path checkPath) throws IOException {
    classpathDependencies = new Hashtable<>();
    AntClassLoader loader = null;
    try {
        loader = getProject().createClassLoader(checkPath);
        Hashtable<String, Object> classpathFileCache = new Hashtable<>();
        Object nullFileMarker = new Object();

        for (String className : dependencyMap.keySet()) {
            log("Determining classpath dependencies for " + className, Project.MSG_DEBUG);
            Vector<String> dependencyList = dependencyMap.get(className);
            Hashtable<File, File> dependencies = new Hashtable<>();
            classpathDependencies.put(className, dependencies);

            for (String dependency : dependencyList) {
                processClasspathDependency(loader, classpathFileCache, nullFileMarker, className, dependency, dependencies);
            }
        }
    } finally {
        if (loader != null) {
            loader.cleanup();
        }
    }
}

private void processClasspathDependency(AntClassLoader loader, Hashtable<String, Object> classpathFileCache, Object nullFileMarker,
                                         String className, String dependency, Hashtable<File, File> dependencies) throws IOException {
    log("Looking for " + dependency, Project.MSG_DEBUG);
    Object classpathFileObject = classpathFileCache.getOrDefault(dependency, nullFileMarker);

    if (classpathFileObject == nullFileMarker) {
        classpathFileObject = resolveClasspathFile(loader, dependency);
        classpathFileCache.put(dependency, classpathFileObject);
    }

    if (classpathFileObject instanceof File) {
        File jarFile = (File) classpathFileObject;
        log("Adding a classpath dependency on " + jarFile, Project.MSG_DEBUG);
        dependencies.put(jarFile, jarFile);
    }
}

private Object resolveClasspathFile(AntClassLoader loader, String dependency) throws IOException {
    if (dependency.startsWith("java.") || dependency.startsWith("javax.")) {
        log("Ignoring base classlib dependency " + dependency, Project.MSG_DEBUG);
        return null;
    }

    URL classURL = loader.getResource(dependency.replace('.', '/') + ".class");
    log("URL is " + classURL, Project.MSG_DEBUG);

    if (classURL != null) {
        return resolveFileFromURL(classURL);
    }
    return null;
}

private File resolveFileFromURL(URL classURL) throws IOException {
    if ("jar".equals(classURL.getProtocol())) {
        String jarFilePath = classURL.getFile();
        int classMarker = jarFilePath.indexOf('!');
        jarFilePath = jarFilePath.substring(0, classMarker);
        if (jarFilePath.startsWith("file:")) {
            return new File(FileUtils.getFileUtils().fromURI(jarFilePath));
        } else {
            throw new IOException("Bizarre nested path in jar: protocol: " + jarFilePath);
        }
    } else if ("file".equals(classURL.getProtocol())) {
        return new File(FileUtils.getFileUtils().fromURI(classURL.toExternalForm()));
    }
    return null;
}