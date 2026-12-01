private void determineDependencies() throws IOException {
    initializeDependencyMaps();
    boolean cacheDirty = false;
    Hashtable dependencyMap = initializeDependencyMap();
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

    processClassFiles(cacheDirty, dependencyMap, cacheFileExists, cacheLastModified);
    processClassPathDependencies(dependencyMap);

    if (cache != null && cacheDirty) {
        writeCachedDependencies(dependencyMap);
    }
}

private void initializeDependencyMaps() {
    affectedClassMap = new Hashtable();
    classFileInfoMap = new Hashtable();
}

private Hashtable initializeDependencyMap() {
    return new Hashtable();
}

private void processClassFiles(boolean cacheDirty, Hashtable dependencyMap, boolean cacheFileExists, long cacheLastModified) throws IOException {
    Enumeration classfileEnum = getClassFiles(destPath).elements();
    while (classfileEnum.hasMoreElements()) {
        ClassFileInfo info = (ClassFileInfo) classfileEnum.nextElement();
        log("Adding class info for " + info.className, Project.MSG_DEBUG);
        classFileInfoMap.put(info.className, info);

        Vector dependencyList = getDependencyList(cacheFileExists, cacheLastModified, info, dependencyMap);
        if (dependencyList == null) {
            DependencyAnalyzer analyzer = new AntAnalyzer();
            dependencyList = getDependencyListFromAnalyzer(info, analyzer);
            cacheDirty = true;
            dependencyMap.put(info.className, dependencyList);
        }

        processDependencyList(info, dependencyList);
    }
}

private Vector getDependencyList(boolean cacheFileExists, long cacheLastModified, ClassFileInfo info, Hashtable dependencyMap) {
    Vector dependencyList = null;
    if (cache != null) {
        if (cacheFileExists && cacheLastModified > info.absoluteFile.lastModified()) {
            dependencyList = (Vector) dependencyMap.get(info.className);
        }
    }
    return dependencyList;
}

private Vector getDependencyListFromAnalyzer(ClassFileInfo info, DependencyAnalyzer analyzer) throws IOException {
    analyzer.addRootClass(info.className);
    analyzer.addClassPath(destPath);
    analyzer.setClosure(false);
    Vector dependencyList = new Vector();
    Enumeration depEnum = analyzer.getClassDependencies();
    while (depEnum.hasMoreElements()) {
        Object o = depEnum.nextElement();
        dependencyList.addElement(o);
        log("Class " + info.className + " depends on " + o, Project.MSG_DEBUG);
    }
    return dependencyList;
}

private void processDependencyList(ClassFileInfo info, Vector dependencyList) {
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

private void processClassPathDependencies(Hashtable dependencyMap) throws IOException {
    classpathDependencies = null;
    Path checkPath = getCheckClassPath();
    if (checkPath != null) {
        classpathDependencies = new Hashtable();
        AntClassLoader loader = null;
        try {
            loader = getProject().createClassLoader(checkPath);
            Hashtable classpathFileCache = new Hashtable();
            Object nullFileMarker = new Object();
            processDependencyMap(dependencyMap, loader, classpathFileCache, nullFileMarker);
        } finally {
            if (loader != null) {
                loader.cleanup();
            }
        }
    } else {
        log("No classpath to check", Project.MSG_DEBUG);
    }
}

private void processDependencyMap(Hashtable dependencyMap, AntClassLoader loader, Hashtable classpathFileCache, Object nullFileMarker) throws IOException {
    for (Enumeration e = dependencyMap.keys(); e.hasMoreElements();) {
        String className = (String) e.nextElement();
        log("Determining classpath dependencies for " + className, Project.MSG_DEBUG);
        Vector dependencyList = (Vector) dependencyMap.get(className);
        Hashtable dependencies = new Hashtable();
        classpathDependencies.put(className, dependencies);
        processDependencyList(loader, classpathFileCache, nullFileMarker, className, dependencyList, dependencies);
    }
}

private void processDependencyList(AntClassLoader loader, Hashtable classpathFileCache, Object nullFileMarker, String className, Vector dependencyList, Hashtable dependencies) throws IOException {
    Enumeration e2 = dependencyList.elements();
    while (e2.hasMoreElements()) {
        String dependency = (String) e2.nextElement();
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
            classpathFileObject = getClasspathFileObjectFromURL(classURL);
        }
    } else {
        log("Ignoring base classlib dependency " + dependency, Project.MSG_DEBUG);
    }
    return classpathFileObject;
}

private Object getClasspathFileObjectFromURL(URL classURL) throws IOException {
    Object classpathFileObject;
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
    return classpathFileObject;
}