private void determineDependencies() throws IOException {
    initializeDependencyMaps();
    boolean cacheDirty = false;
    Hashtable<String, Vector<String>> dependencyMap = initializeDependencyMap();
    Enumeration<ClassFileInfo> classfileEnum = getClassFiles(destPath).elements();

    while (classfileEnum.hasMoreElements()) {
        ClassFileInfo info = classfileEnum.nextElement();
        Vector<String> dependencyList = getDependencyList(dependencyMap, info);
        cacheDirty = updateDependencyMap(dependencyMap, info, dependencyList) || cacheDirty;
        updateAffectedClassMap(dependencyList, info);
    }

    updateClasspathDependencies(dependencyMap);
    if (cache != null && cacheDirty) {
        writeCachedDependencies(dependencyMap);
    }
}

private void initializeDependencyMaps() {
    affectedClassMap = new Hashtable<>();
    classFileInfoMap = new Hashtable<>();
}

private Hashtable<String, Vector<String>> initializeDependencyMap() throws IOException {
    Hashtable<String, Vector<String>> dependencyMap = new Hashtable<>();
    if (cache != null) {
        File cacheFile = new File(cache, CACHE_FILE_NAME);
        if (cacheFile.exists()) {
            dependencyMap = readCachedDependencies(cacheFile);
        }
    }
    return dependencyMap;
}

private Vector<String> getDependencyList(Hashtable<String, Vector<String>> dependencyMap, ClassFileInfo info) throws IOException {
    Vector<String> dependencyList = null;
    if (cache != null && isCacheValid(info)) {
        dependencyList = dependencyMap.get(info.className);
    }
    if (dependencyList == null) {
        dependencyList = readDependenciesFromClassFile(info);
    }
    return dependencyList;
}

private boolean isCacheValid(ClassFileInfo info) {
    File cacheFile = new File(cache, CACHE_FILE_NAME);
    return cacheFile.exists() && cacheFile.lastModified() > info.absoluteFile.lastModified();
}

private Vector<String> readDependenciesFromClassFile(ClassFileInfo info) throws IOException {
    DependencyAnalyzer analyzer = new AntAnalyzer();
    analyzer.addRootClass(info.className);
    analyzer.addClassPath(destPath);
    analyzer.setClosure(false);
    Vector<String> dependencyList = new Vector<>();
    Enumeration<String> depEnum = analyzer.getClassDependencies();
    while (depEnum.hasMoreElements()) {
        String o = depEnum.nextElement();
        dependencyList.addElement(o);
    }
    return dependencyList;
}

private boolean updateDependencyMap(Hashtable<String, Vector<String>> dependencyMap, ClassFileInfo info, Vector<String> dependencyList) {
    if (!dependencyMap.containsKey(info.className)) {
        dependencyMap.put(info.className, dependencyList);
        return true;
    }
    return false;
}

private void updateAffectedClassMap(Vector<String> dependencyList, ClassFileInfo info) {
    Enumeration<String> depEnum = dependencyList.elements();
    while (depEnum.hasMoreElements()) {
        String dependentClass = depEnum.nextElement();
        Hashtable<String, ClassFileInfo> affectedClasses = affectedClassMap.getOrDefault(dependentClass, new Hashtable<>());
        affectedClasses.put(info.className, info);
        affectedClassMap.put(dependentClass, affectedClasses);
    }
}

private void updateClasspathDependencies(Hashtable<String, Vector<String>> dependencyMap) throws IOException {
    Path checkPath = getCheckClassPath();
    if (checkPath != null) {
        classpathDependencies = new Hashtable<>();
        try (AntClassLoader loader = getProject().createClassLoader(checkPath)) {
            Hashtable<String, Object> classpathFileCache = new Hashtable<>();
            Object nullFileMarker = new Object();
            for (String className : dependencyMap.keySet()) {
                Vector<String> dependencyList = dependencyMap.get(className);
                Hashtable<File, File> dependencies = new Hashtable<>();
                classpathDependencies.put(className, dependencies);
                for (String dependency : dependencyList) {
                    updateClasspathFileCache(loader, classpathFileCache, nullFileMarker, className, dependency, dependencies);
                }
            }
        }
    }
}

private void updateClasspathFileCache(AntClassLoader loader, Hashtable<String, Object> classpathFileCache, Object nullFileMarker, String className, String dependency, Hashtable<File, File> dependencies) throws IOException {
    Object classpathFileObject = classpathFileCache.getOrDefault(dependency, nullFileMarker);
    if (classpathFileObject == nullFileMarker) {
        classpathFileObject = getClasspathFileObject(loader, dependency, nullFileMarker);
        classpathFileCache.put(dependency, classpathFileObject);
    }
    if (classpathFileObject != nullFileMarker) {
        File jarFile = (File) classpathFileObject;
        dependencies.put(jarFile, jarFile);
    }
}

private Object getClasspathFileObject(AntClassLoader loader, String dependency, Object nullFileMarker) throws IOException {
    if (!dependency.startsWith("java.") && !dependency.startsWith("javax.")) {
        URL classURL = loader.getResource(dependency.replace('.', '/') + ".class");
        if (classURL != null) {
            return getClasspathFileFromURL(classURL);
        }
    }
    return nullFileMarker;
}

private Object getClasspathFileFromURL(URL classURL) throws IOException {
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