private void determineDependencies() throws IOException {
    initializeMaps();
    boolean cacheDirty = false;
    Hashtable<String, Vector<String>> dependencyMap = initializeDependencyMap();
    Enumeration<ClassFileInfo> classfileEnum = getClassFiles(destPath).elements();

    while (classfileEnum.hasMoreElements()) {
        ClassFileInfo info = classfileEnum.nextElement();
        log("Adding class info for " + info.className, Project.MSG_DEBUG);
        classFileInfoMap.put(info.className, info);
        Vector<String> dependencyList = getDependencyList(dependencyMap, info, cacheFileExists, cacheLastModified);
        cacheDirty = updateDependencyMapAndAffectedClassMap(dependencyMap, info, dependencyList, cacheDirty);
    }

    determineClasspathDependencies(dependencyMap);
    if (cache != null && cacheDirty) {
        writeCachedDependencies(dependencyMap);
    }
}

private void initializeMaps() {
    affectedClassMap = new Hashtable<>();
    classFileInfoMap = new Hashtable<>();
}

private Hashtable<String, Vector<String>> initializeDependencyMap() throws IOException {
    Hashtable<String, Vector<String>> dependencyMap = new Hashtable<>();
    if (cache != null) {
        File cacheFile = new File(cache, CACHE_FILE_NAME);
        cacheFileExists = cacheFile.exists();
        cacheLastModified = cacheFile.lastModified();
        if (cacheFileExists) {
            dependencyMap = readCachedDependencies(cacheFile);
        }
    }
    return dependencyMap;
}

private Vector<String> getDependencyList(Hashtable<String, Vector<String>> dependencyMap, ClassFileInfo info, boolean cacheFileExists, long cacheLastModified) throws IOException {
    Vector<String> dependencyList = null;
    if (cache != null) {
        if (cacheFileExists && cacheLastModified > info.absoluteFile.lastModified()) {
            dependencyList = dependencyMap.get(info.className);
        }
    }
    if (dependencyList == null) {
        dependencyList = readDependenciesFromInfo(info);
    }
    return dependencyList;
}

private Vector<String> readDependenciesFromInfo(ClassFileInfo info) throws IOException {
    DependencyAnalyzer analyzer = new AntAnalyzer();
    analyzer.addRootClass(info.className);
    analyzer.addClassPath(destPath);
    analyzer.setClosure(false);
    Vector<String> dependencyList = new Vector<>();
    Enumeration<String> depEnum = analyzer.getClassDependencies();
    while (depEnum.hasMoreElements()) {
        String o = depEnum.nextElement();
        dependencyList.addElement(o);
        log("Class " + info.className + " depends on " + o, Project.MSG_DEBUG);
    }
    return dependencyList;
}

private boolean updateDependencyMapAndAffectedClassMap(Hashtable<String, Vector<String>> dependencyMap, ClassFileInfo info, Vector<String> dependencyList, boolean cacheDirty) {
    cacheDirty = true;
    dependencyMap.put(info.className, dependencyList);
    Enumeration<String> depEnum = dependencyList.elements();
    while (depEnum.hasMoreElements()) {
        String dependentClass = depEnum.nextElement();
        Hashtable<String, ClassFileInfo> affectedClasses = affectedClassMap.get(dependentClass);
        if (affectedClasses == null) {
            affectedClasses = new Hashtable<>();
            affectedClassMap.put(dependentClass, affectedClasses);
        }
        affectedClasses.put(info.className, info);
        log(dependentClass + " affects " + info.className, Project.MSG_DEBUG);
    }
    return cacheDirty;
}

private void determineClasspathDependencies(Hashtable<String, Vector<String>> dependencyMap) throws IOException {
    classpathDependencies = null;
    Path checkPath = getCheckClassPath();
    if (checkPath != null) {
        classpathDependencies = new Hashtable<>();
        AntClassLoader loader = null;
        try {
            loader = getProject().createClassLoader(checkPath);
            Hashtable<String, Object> classpathFileCache = new Hashtable<>();
            Object nullFileMarker = new Object();
            updateClasspathDependencies(dependencyMap, loader, classpathFileCache, nullFileMarker);
        } finally {
            if (loader != null) {
                loader.cleanup();
            }
        }
    } else {
        log("No classpath to check", Project.MSG_DEBUG);
    }
}

private void updateClasspathDependencies(Hashtable<String, Vector<String>> dependencyMap, AntClassLoader loader, Hashtable<String, Object> classpathFileCache, Object nullFileMarker) throws IOException {
    for (Enumeration<String> e = dependencyMap.keys(); e.hasMoreElements();) {
        String className = e.nextElement();
        log("Determining classpath dependencies for " + className, Project.MSG_DEBUG);
        Vector<String> dependencyList = dependencyMap.get(className);
        Hashtable<File, File> dependencies = new Hashtable<>();
        classpathDependencies.put(className, dependencies);
        updateDependenciesForClass(loader, classpathFileCache, nullFileMarker, className, dependencyList, dependencies);
    }
}

private void updateDependenciesForClass(AntClassLoader loader, Hashtable<String, Object> classpathFileCache, Object nullFileMarker, String className, Vector<String> dependencyList, Hashtable<File, File> dependencies) throws IOException {
    Enumeration<String> e2 = dependencyList.elements();
    while (e2.hasMoreElements()) {
        String dependency = e2.nextElement();
        log("Looking for " + dependency, Project.MSG_DEBUG);
        Object classpathFileObject = classpathFileCache.get(dependency);
        if (classpathFileObject == null) {
            classpathFileObject = getClasspathFileObject(loader, nullFileMarker, dependency);
            classpathFileCache.put(dependency, classpathFileObject);
        }
        if (classpathFileObject != nullFileMarker) {
            File jarFile = (File) classpathFileObject;
            log("Adding a classpath dependency on " + jarFile, Project.MSG_DEBUG);
            dependencies.put(jarFile, jarFile);
        }
    }
}

private Object getClasspathFileObject(AntClassLoader loader, Object nullFileMarker, String dependency) throws IOException {
    Object classpathFileObject = nullFileMarker;
    if (!dependency.startsWith("java.") && !dependency.startsWith("javax.")) {
        URL classURL = loader.getResource(dependency.replace('.', '/') + ".class");
        log("URL is " + classURL, Project.MSG_DEBUG);
        if (classURL != null) {
            classpathFileObject = getClasspathFileFromURL(classURL, nullFileMarker);
        }
    } else {
        log("Ignoring base classlib dependency " + dependency, Project.MSG_DEBUG);
    }
    return classpathFileObject;
}

private Object getClasspathFileFromURL(URL classURL, Object nullFileMarker) throws IOException {
    Object classpathFileObject = nullFileMarker;
    if (classURL.getProtocol().equals("jar")) {
        classpathFileObject = getJarFileFromURL(classURL);
    } else if (classURL.getProtocol().equals("file")) {
        classpathFileObject = new File(FileUtils.getFileUtils().fromURI(classURL.toExternalForm()));
    }
    return classpathFileObject;
}

private File getJarFileFromURL(URL classURL) throws IOException {
    String jarFilePath = classURL.getFile();
    int classMarker = jarFilePath.indexOf('!');
    jarFilePath = jarFilePath.substring(0, classMarker);
    if (jarFilePath.startsWith("file:")) {
        return new File(FileUtils.getFileUtils().fromURI(jarFilePath));
    } else {
        throw new IOException("Bizarre nested path in jar: protocol: " + jarFilePath);
    }
}