private void determineDependencies() throws IOException {
    initializeMaps();
    Hashtable<String, Vector<String>> dependencyMap = initializeDependencyMap();
    Enumeration<ClassFileInfo> classfileEnum = getClassFiles(destPath).elements();
    processClassFiles(classfileEnum, dependencyMap);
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
        if (cacheFile.exists()) {
            dependencyMap = readCachedDependencies(cacheFile);
            cacheFileExists = true;
            cacheLastModified = cacheFile.lastModified();
        }
    }
    return dependencyMap;
}

private void processClassFiles(Enumeration<ClassFileInfo> classfileEnum, Hashtable<String, Vector<String>> dependencyMap) throws IOException {
    while (classfileEnum.hasMoreElements()) {
        ClassFileInfo info = processSingleClassFile(classfileEnum.nextElement(), dependencyMap);
        classFileInfoMap.put(info.className, info);
    }
}

private ClassFileInfo processSingleClassFile(ClassFileInfo info, Hashtable<String, Vector<String>> dependencyMap) throws IOException {
    log("Adding class info for " + info.className, Project.MSG_DEBUG);
    Vector<String> dependencyList = getDependencyList(info, dependencyMap);
    processDependencies(info, dependencyList);
    return info;
}

private Vector<String> getDependencyList(ClassFileInfo info, Hashtable<String, Vector<String>> dependencyMap) throws IOException {
    Vector<String> dependencyList = null;
    if (cache != null && cacheFileExists && cacheLastModified > info.absoluteFile.lastModified()) {
        dependencyList = dependencyMap.get(info.className);
    }
    if (dependencyList == null) {
        dependencyList = readDependenciesFromClassFile(info);
        cacheDirty = true;
        dependencyMap.put(info.className, dependencyList);
    }
    return dependencyList;
}

private Vector<String> readDependenciesFromClassFile(ClassFileInfo info) throws IOException {
    DependencyAnalyzer analyzer = new AntAnalyzer();
    analyzer.addRootClass(info.className);
    analyzer.addClassPath(destPath);
    analyzer.setClosure(false);
    Vector<String> dependencyList = new Vector<>();
    Enumeration<String> depEnum = analyzer.getClassDependencies();
    while (depEnum.hasMoreElements()) {
        String dependency = depEnum.nextElement();
        dependencyList.addElement(dependency);
        log("Class " + info.className + " depends on " + dependency, Project.MSG_DEBUG);
    }
    return dependencyList;
}

private void processDependencies(ClassFileInfo info, Vector<String> dependencyList) {
    Enumeration<String> depEnum = dependencyList.elements();
    while (depEnum.hasMoreElements()) {
        String dependentClass = depEnum.nextElement();
        Hashtable<String, ClassFileInfo> affectedClasses = getAffectedClasses(dependentClass);
        affectedClasses.put(info.className, info);
        log(dependentClass + " affects " + info.className, Project.MSG_DEBUG);
    }
}

private Hashtable<String, ClassFileInfo> getAffectedClasses(String dependentClass) {
    Hashtable<String, ClassFileInfo> affectedClasses = affectedClassMap.get(dependentClass);
    if (affectedClasses == null) {
        affectedClasses = new Hashtable<>();
        affectedClassMap.put(dependentClass, affectedClasses);
    }
    return affectedClasses;
}

private void determineClasspathDependencies(Hashtable<String, Vector<String>> dependencyMap) throws IOException {
    Path checkPath = getCheckClassPath();
    if (checkPath != null) {
        classpathDependencies = new Hashtable<>();
        try (AntClassLoader loader = getProject().createClassClassLoader(checkPath)) {
            determineClasspathDependenciesForClasses(dependencyMap, loader);
        }
    } else {
        log("No classpath to check", Project.MSG_DEBUG);
    }
}

private void determineClasspathDependenciesForClasses(Hashtable<String, Vector<String>> dependencyMap, AntClassLoader loader) throws IOException {
    Hashtable<String, Object> classpathFileCache = new Hashtable<>();
    Object nullFileMarker = new Object();
    for (Enumeration<String> e = dependencyMap.keys(); e.hasMoreElements();) {
        String className = e.nextElement();
        log("Determining classpath dependencies for " + className, Project.MSG_DEBUG);
        Vector<String> dependencyList = dependencyMap.get(className);
        Hashtable<File, File> dependencies = new Hashtable<>();
        classpathDependencies.put(className, dependencies);
        determineClasspathDependenciesForSingleClass(loader, classpathFileCache, nullFileMarker, className, dependencyList, dependencies);
    }
}

private void determineClasspathDependenciesForSingleClass(AntClassLoader loader, Hashtable<String, Object> classpathFileCache, Object nullFileMarker, String className, Vector<String> dependencyList, Hashtable<File, File> dependencies) throws IOException {
    Enumeration<String> e2 = dependencyList.elements();
    while (e2.hasMoreElements()) {
        String dependency = e2.nextElement();
        log("Looking for " + dependency, Project.MSG_DEBUG);
        Object classpathFileObject = getClasspathFileObject(loader, classpathFileCache, nullFileMarker, className, dependency);
        if (classpathFileObject != nullFileMarker) {
            File jarFile = (File) classpathFileObject;
            log("Adding a classpath dependency on " + jarFile, Project.MSG_DEBUG);
            dependencies.put(jarFile, jarFile);
        }
    }
}

private Object getClasspathFileObject(AntClassLoader loader, Hashtable<String, Object> classpathFileCache, Object nullFileMarker, String className, String dependency) throws IOException {
    Object classpathFileObject = classpathFileCache.get(dependency);
    if (classpathFileObject == null) {
        classpathFileObject = getClasspathFileObjectFromLoader(loader, className, dependency, nullFileMarker);
        classpathFileCache.put(dependency, classpathFileObject);
    }
    return classpathFileObject;
}

private Object getClasspathFileObjectFromLoader(AntClassLoader loader, String className, String dependency, Object nullFileMarker) throws IOException {
    Object classpathFileObject = nullFileMarker;
    if (!dependency.startsWith("java.") && !dependency.startsWith("javax.")) {
        URL classURL = loader.getResource(dependency.replace('.', '/') + ".class");
        log("URL is " + classURL, Project.MSG_DEBUG);
        if (classURL != null) {
            classpathFileObject = getClasspathFileObjectFromURL(className, dependency, classURL);
        }
    } else {
        log("Ignoring base classlib dependency " + dependency, Project.MSG_DEBUG);
    }
    return classpathFileObject;
}

private Object getClasspathFileObjectFromURL(String className, String dependency, URL classURL) throws IOException {
    Object classpathFileObject;
    if (classURL.getProtocol().equals("jar")) {
        classpathFileObject = getClasspathFileObjectFromJarURL(classURL);
    } else if (classURL.getProtocol().equals("file")) {
        classpathFileObject = getClasspathFileObjectFromFileURL(classURL);
    } else {
        throw new IOException("Unsupported protocol: " + classURL.getProtocol());
    }
    log("Class " + className + " depends on " + classpathFileObject + " due to " + dependency, Project.MSG_DEBUG);
    return classpathFileObject;
}

private File getClasspathFileObjectFromJarURL(URL classURL) throws IOException {
    String jarFilePath = classURL.getFile();
    int classMarker = jarFilePath.indexOf('!');
    jarFilePath = jarFilePath.substring(0, classMarker);
    if (jarFilePath.startsWith("file:")) {
        return new File(FileUtils.getFileUtils().fromURI(jarFilePath));
    } else {
        throw new IOException("Bizarre nested path in jar: protocol: " + jarFilePath);
    }
}

private File getClasspathFileObjectFromFileURL(URL classURL) {
    return new File(FileUtils.getFileUtils().fromURI(classURL.toExternalForm()));
}