private void determineDependencies() throws IOException {
    initializeDependencyMaps();
    boolean cacheDirty = false;

    Hashtable dependencyMap = initializeDependencyMapFromCache();
    cacheDirty = processClassFiles(dependencyMap, cacheDirty);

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
    affectedClassMap = new Hashtable();
    classFileInfoMap = new Hashtable();
}

private Hashtable initializeDependencyMapFromCache() throws IOException {
    Hashtable dependencyMap = new Hashtable();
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
    return dependencyMap;
}

private boolean processClassFiles(Hashtable dependencyMap, boolean cacheDirty) throws IOException {
    Enumeration classfileEnum = getClassFiles(destPath).elements();
    while (classfileEnum.hasMoreElements()) {
        ClassFileInfo info = (ClassFileInfo) classfileEnum.nextElement();
        log("Adding class info for " + info.className, Project.MSG_DEBUG);
        classFileInfoMap.put(info.className, info);

        Vector dependencyList = getDependencyList(dependencyMap, info);
        if (dependencyList == null) {
            dependencyList = readDependenciesFromClassFile(info);
            cacheDirty = true;
            dependencyMap.put(info.className, dependencyList);
        }

        processDependencies(dependencyList, info);
    }
    return cacheDirty;
}

private Vector getDependencyList(Hashtable dependencyMap, ClassFileInfo info) {
    Vector dependencyList = null;
    if (cache != null) {
        if (cacheFileExists && cacheLastModified > info.absoluteFile.lastModified()) {
            dependencyList = (Vector) dependencyMap.get(info.className);
        }
    }
    return dependencyList;
}

private Vector readDependenciesFromClassFile(ClassFileInfo info) throws IOException {
    DependencyAnalyzer analyzer = new AntAnalyzer();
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

private void processDependencies(Vector dependencyList, ClassFileInfo info) {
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

private void determineClasspathDependencies(Hashtable dependencyMap, Path checkPath) throws IOException {
    classpathDependencies = new Hashtable();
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
            processClasspathDependencies(dependencyList, className, dependencies, classpathFileCache, nullFileMarker, loader);
        }
    } finally {
        if (loader != null) {
            loader.cleanup();
        }
    }
}

private void processClasspathDependencies(Vector dependencyList, String className, Hashtable dependencies, Hashtable classpathFileCache, Object nullFileMarker, AntClassLoader loader) throws IOException {
    Enumeration e2 = dependencyList.elements();
    while (e2.hasMoreElements()) {
        String dependency = (String) e2.nextElement();
        log("Looking for " + dependency, Project.MSG_DEBUG);
        Object classpathFileObject = classpathFileCache.get(dependency);
        if (classpathFileObject == null) {
            classpathFileObject = getClasspathFileObject(dependency, nullFileMarker, loader);
            classpathFileCache.put(dependency, classpathFileObject);
        }
        if (classpathFileObject != nullFileMarker) {
            File jarFile = (File) classpathFileObject;
            log("Adding a classpath dependency on " + jarFile, Project.MSG_DEBUG);
            dependencies.put(jarFile, jarFile);
        }
    }
}

private Object getClasspathFileObject(String dependency, Object nullFileMarker, AntClassLoader loader) throws IOException {
    Object classpathFileObject = nullFileMarker;

    if (!dependency.startsWith("java.") && !dependency.startsWith("javax.")) {
        URL classURL = loader.getResource(dependency.replace('.', '/') + ".class");
        log("URL is " + classURL, Project.MSG_DEBUG);
        if (classURL != null) {
            classpathFileObject = getClasspathFileFromURL(classURL, classpathFileObject);
        }
    } else {
        log("Ignoring base classlib dependency " + dependency, Project.MSG_DEBUG);
    }
    return classpathFileObject;
}

private Object getClasspathFileFromURL(URL classURL, Object classpathFileObject) throws IOException {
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