public void printElementDecl(PrintWriter out, Project p, String name, Class element) {
    if (visited.containsKey(name)) {
        return;
    }
    visited.put(name, "");

    IntrospectionHelper ih = getIntrospectionHelper(p, element);
    if (ih == null) {
        return;
    }

    StringBuilder sb = new StringBuilder("<!ELEMENT ");
    sb.append(name).append(" ");

    if (org.apache.tools.ant.types.Reference.class.equals(element)) {
        appendReferenceElement(sb, name);
        out.println(sb);
        return;
    }

    Vector v = getNestedElements(ih, element);
    appendNestedElements(sb, v);
    out.println(sb);

    sb = new StringBuilder("<!ATTLIST ");
    sb.append(name);
    sb.append(LINE_SEP).append("          id ID #IMPLIED");

    appendAttributes(sb, ih);
    out.println(sb);

    printNestedElementDeclarations(out, p, ih, v);
}

private IntrospectionHelper getIntrospectionHelper(Project p, Class element) {
    try {
        return IntrospectionHelper.getHelper(p, element);
    } catch (Throwable t) {
        return null;
    }
}

private void appendReferenceElement(StringBuilder sb, String name) {
    sb.append("EMPTY>").append(LINE_SEP);
    sb.append("<!ATTLIST ").append(name);
    sb.append(LINE_SEP).append("          id ID #IMPLIED");
    sb.append(LINE_SEP).append("          refid IDREF #IMPLIED");
    sb.append(">").append(LINE_SEP);
}

private Vector getNestedElements(IntrospectionHelper ih, Class element) {
    Vector v = new Vector();
    if (ih.supportsCharacters()) {
        v.addElement("#PCDATA");
    }

    if (TaskContainer.class.isAssignableFrom(element)) {
        v.addElement(TASKS);
    }

    Enumeration e = ih.getNestedElements();
    while (e.hasMoreElements()) {
        v.addElement(e.nextElement());
    }

    return v;
}

private void appendNestedElements(StringBuilder sb, Vector v) {
    if (v.isEmpty()) {
        sb.append("EMPTY");
    } else {
        appendNestedElementNames(sb, v);
    }
    sb.append(">");
}

private void appendNestedElementNames(StringBuilder sb, Vector v) {
    sb.append("(");
    final int count = v.size();
    for (int i = 0; i < count; i++) {
        if (i != 0) {
            sb.append(" | ");
        }
        sb.append(v.elementAt(i));
    }
    sb.append(")");
    if (count > 1 || !v.elementAt(0).equals("#PCDATA")) {
        sb.append("*");
    }
}

private void appendAttributes(StringBuilder sb, IntrospectionHelper ih) {
    Enumeration e = ih.getAttributes();
    while (e.hasMoreElements()) {
        String attrName = (String) e.nextElement();
        if (!"id".equals(attrName)) {
            appendAttribute(sb, ih, attrName);
        }
    }
    sb.append(">").append(LINE_SEP);
}

private void appendAttribute(StringBuilder sb, IntrospectionHelper ih, String attrName) {
    sb.append(LINE_SEP).append("          ")
        .append(attrName).append(" ");
    Class type = ih.getAttributeType(attrName);
    appendAttributeType(sb, type);
    sb.append("#IMPLIED");
}

private void appendAttributeType(StringBuilder sb, Class type) {
    if (type.equals(java.lang.Boolean.class) || type.equals(java.lang.Boolean.TYPE)) {
        sb.append(BOOLEAN).append(" ");
    } else if (Reference.class.isAssignableFrom(type)) {
        sb.append("IDREF ");
    } else if (EnumeratedAttribute.class.isAssignableFrom(type)) {
        appendEnumeratedAttribute(sb, type);
    } else if (isEnum(type)) {
        appendEnumAttribute(sb, type);
    } else {
        sb.append("CDATA ");
    }
}

private boolean isEnum(Class type) {
    return type.getSuperclass() != null && type.getSuperclass().getName().equals("java.lang.Enum");
}

private void appendEnumeratedAttribute(StringBuilder sb, Class type) {
    try {
        EnumeratedAttribute ea = (EnumeratedAttribute) type.newInstance();
        String[] values = ea.getValues();
        if (values == null || values.length == 0 || !areNmtokens(values)) {
            sb.append("CDATA ");
        } else {
            appendValues(sb, values);
        }
    } catch (InstantiationException | IllegalAccessException ie) {
        sb.append("CDATA ");
    }
}

private void appendEnumAttribute(StringBuilder sb, Class type) {
    try {
        Object[] values = (Object[]) type.getMethod("values", (Class[]) null).invoke(null, (Object[]) null);
        if (values.length == 0) {
            sb.append("CDATA ");
        } else {
            appendEnumValues(sb, type, values);
        }
    } catch (Exception x) {
        sb.append("CDATA ");
    }
}

private void appendValues(StringBuilder sb, String[] values) {
    sb.append("(");
    for (int i = 0; i < values.length; i++) {
        if (i != 0) {
            sb.append(" | ");
        }
        sb.append(values[i]);
    }
    sb.append(") ");
}

private void appendEnumValues(StringBuilder sb, Class type, Object[] values) throws Exception {
    sb.append('(');
    for (int i = 0; i < values.length; i++) {
        if (i != 0) {
            sb.append(" | ");
        }
        sb.append(type.getMethod("name", (Class[]) null).invoke(values[i], (Object[]) null));
    }
    sb.append(") ");
}

private void printNestedElementDeclarations(PrintWriter out, Project p, IntrospectionHelper ih, Vector v) {
    final int count = v.size();
    for (int i = 0; i < count; i++) {
        String nestedName = (String) v.elementAt(i);
        if (!"#PCDATA".equals(nestedName) && !TASKS.equals(nestedName) && !TYPES.equals(nestedName)) {
            printElementDecl(out, p, nestedName, ih.getElementType(nestedName));
        }
    }
}