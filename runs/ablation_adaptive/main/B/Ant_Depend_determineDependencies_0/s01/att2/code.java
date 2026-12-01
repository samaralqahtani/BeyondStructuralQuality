private void determineDependencies() throws IOException {
    initializeDependencyMaps();
    boolean cacheDirty = false;
    Hashtable<String, Vector<String>> dependencyMap = initializeDependencyMap();
    File cacheFile = null;
    boolean cacheFileExists = true;
    long cacheLastModified = Long.MAX_VALUE;

    if (cache != null) {
        cacheFile = new File(cache, CACHE_FILE_NAME);
        cacheFileExists = cacheFile.exists();
        cacheLastModified = cacheFile.lastModified();
        if (cacheFileExists) {
            dependencyMap = readCachedDependencies(cacheFile);
        }
    }

    processClassFiles(dependencyMap, cacheFileExists, cacheLastModified);
    processClassPathDependencies(dependencyMap);

    if (cache != null && cacheDirty) {
        writeCachedDependencies(dependencyMap);
    }
}

private void initializeDependencyMaps() {
    affectedClassMap = new Hashtable<>();
    classFileInfoMap = new Hashtable<>();
}

private Hashtable<String, Vector<String>> initializeDependencyMap() {
    return new Hashtable<>();
}

private void processClassFiles(Hashtable<String, Vector<String>> dependencyMap, boolean cacheFileExists, long cacheLastModified) throws IOException {
    Enumeration<ClassFileInfo> classfileEnum = getClassFiles(destPath).elements();
    while (classfileEnum.hasMoreElements()) {
        ClassFileInfo info = classfileEnum.nextElement();
        log("Adding class info for " + info.className, Project.MSG_DEBUG);
        classFileInfoMap.put(info.className, info);

        Vector<String> dependencyList = getDependencyList(dependencyMap, cacheFileExists, cacheLastModified, info);
        processDependencies(dependencyList, info);
    }
}

private Vector<String> getDependencyList(Hashtable<String, Vector<String>> dependencyMap, boolean cacheFileExists, long cacheLastModified, ClassFileInfo info) throws IOException {
    Vector<String> dependencyList = null;

    if (cache != null) {
        if (cacheFileExists && cacheLastModified > info.absoluteFile.lastModified()) {
            dependencyList = dependencyMap.get(info.className);
        }
    }

    if (dependencyList == null) {
        dependencyList = readDependenciesFromInfo(info);
        dependencyMap.put(info.className, dependencyList);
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

private void processDependencies(Vector<String> dependencyList, ClassFileInfo info) {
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

private void processClassPathDependencies(Hashtable<String, Vector<String>> dependencyMap) throws IOException {
    classpathDependencies = null;
    Path checkPath = getCheckClassPath();
    if (checkPath != null) {
        determineClassPathDependencies(dependencyMap, checkPath);
    } else {
        log("No classpath to check", Project.MSG_DEBUG);
    }
}

private void determineClassPathDependencies(Hashtable<String, Vector<String>> dependencyMap, Path checkPath) throws IOException {
    classpathDependencies = new Hashtable<>();
    AntClassLoader loader = null;
    try {
        loader = getProject().createClassLoader(checkPath);
        Hashtable<String, Object> classpathFileCache = new Hashtable<>();
        Object nullFileMarker = new Object();
        for (Enumeration<String> e = dependencyMap.keys(); e.hasMoreElements();) {
            String className = e.nextElement();
            log("Determining classpath dependencies for " + className, Project.MSG_DEBUG);
            Vector<String> dependencyList = dependencyMap.get(className);
            Hashtable<File, File> dependencies = new Hashtable<>();
            classpathDependencies.put(className, dependencies);
            processClassPathDependencyList(dependencyList, className, classpathFileCache, nullFileMarker, dependencies, loader);
        }
    } finally {
        if (loader != null) {
            loader.cleanup();
        }
    }
}

private void processClassPathDependencyList(Vector<String> dependencyList, String className, Hashtable<String, Object> classpathFileCache, Object nullFileMarker, Hashtable<File, File> dependencies, AntClassLoader loader) throws IOException {
    Enumeration<String> e2 = dependencyList.elements();
    while (e2.hasMoreElements()) {
        String dependency = e2.nextElement();
        log("Looking for " + dependency, Project.MSG_DEBUG);
        Object classpathFileObject = getClassPathFileObject(classpathFileCache, nullFileMarker, dependency, loader);
        if (classpathFileObject != nullFileMarker) {
            File jarFile = (File) classpathFileObject;
            log("Adding a classpath dependency on " + jarFile, Project.MSG_DEBUG);
            dependencies.put(jarFile, jarFile);
        }
    }
}

private Object getClassPathFileObject(Hashtable<String, Object> classpathFileCache, Object nullFileMarker, String dependency, AntClassLoader loader) throws IOException {
    Object classpathFileObject = classpathFileCache.get(dependency);
    if (classpathFileObject == null) {
        classpathFileObject = getClassPathFileObjectFromDependency(classpathFileCache, nullFileMarker, dependency, loader);
    }
    return classpathFileObject;
}

private Object getClassPathFileObjectFromDependency(Hashtable<String, Object> classpathFileCache, Object nullFileMarker, String dependency, AntClassLoader loader) throws IOException {
    Object classpathFileObject = nullFileMarker;

    if (!dependency.startsWith("java.") && !dependency.startsWith("javax.")) {
        URL classURL = loader.getResource(dependency.replace('.', '/') + ".class");
        log("URL is " + classURL, Project.MSG_DEBUG);
        if (classURL != null) {
            classpathFileObject = getClassPathFileObjectFromURL(classURL);
        }
    } else {
        log("Ignoring base classlib dependency " + dependency, Project.MSG_DEBUG);
    }
    classpathFileCache.put(dependency, classpathFileObject);

    return classpathFileObject;
}

private Object getClassPathFileObjectFromURL(URL classURL) throws IOException {
    Object classpathFileObject = null;

    if (classURL.getProtocol().equals("jar")) {
        String jarFilePath = classURL.getFile();
        int classMarker = jarFilePath.indexOf('!');
        jarFilePath = jarFilePath.substring(0, classMarker);
        if (jarFilePath.startsWith("file:")) {
            classpathFileObject = new File(FileUtils.getFileUtils().fromURI(jarFilePath));
        } else {
            throw new IOException("Bizarre nested path in jar: protocol: " + jarFilePath);
        }
    } else if (classURL.getProtocol().equals("file")) {
        classpathFileObject = new File(FileUtils.getFileUtils().fromURI(classURL.toExternalForm()));
    }
    log("Class " + className + " depends on " + classpathFileObject + " due to " + dependency, Project.MSG_DEBUG);

    return classpathFileObject;
}