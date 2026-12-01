public void printElementDecl(PrintWriter out, Project p, String name, Class element) {
    if (visited.containsKey(name)) {
        return;
    }
    visited.put(name, "");

    IntrospectionHelper ih = getIntrospectionHelper(p, element);
    if (ih == null) {
        return;
    }

    StringBuffer sb = new StringBuffer("<!ELEMENT ");
    sb.append(name).append(" ");

    if (isReferenceElement(element, sb)) {
        out.println(sb);
        return;
    }

    Vector v = getNestedElements(ih);
    appendElementContent(sb, v);
    out.println(sb);

    sb = new StringBuffer("<!ATTLIST ");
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

private boolean isReferenceElement(Class element, StringBuffer sb) {
    if (org.apache.tools.ant.types.Reference.class.equals(element)) {
        sb.append("EMPTY>").append(LINE_SEP);
        sb.append("<!ATTLIST ").append(name);
        sb.append(LINE_SEP).append("          id ID #IMPLIED");
        sb.append(LINE_SEP).append("          refid IDREF #IMPLIED");
        sb.append(">").append(LINE_SEP);
        return true;
    }
    return false;
}

private Vector getNestedElements(IntrospectionHelper ih) {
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

private void appendElementContent(StringBuffer sb, Vector v) {
    if (v.isEmpty()) {
        sb.append("EMPTY");
    } else {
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
    sb.append(">");
}

private void appendAttributes(StringBuffer sb, IntrospectionHelper ih) {
    Enumeration e = ih.getAttributes();
    while (e.hasMoreElements()) {
        String attrName = (String) e.nextElement();
        if (!"id".equals(attrName)) {
            appendAttribute(sb, ih, attrName);
        }
    }
    sb.append(">").append(LINE_SEP);
}

private void appendAttribute(StringBuffer sb, IntrospectionHelper ih, String attrName) {
    sb.append(LINE_SEP).append("          ").append(attrName).append(" ");
    Class type = ih.getAttributeType(attrName);
    if (isBooleanType(type)) {
        sb.append(BOOLEAN).append(" ");
    } else if (isReferenceType(type)) {
        sb.append("IDREF ");
    } else if (isEnumeratedAttributeType(type)) {
        appendEnumeratedAttribute(sb, type);
    } else if (isEnumType(type)) {
        appendEnumAttribute(sb, type);
    } else {
        sb.append("CDATA ");
    }
    sb.append("#IMPLIED");
}

private boolean isBooleanType(Class type) {
    return type.equals(java.lang.Boolean.class) || type.equals(java.lang.Boolean.TYPE);
}

private boolean isReferenceType(Class type) {
    return Reference.class.isAssignableFrom(type);
}

private boolean isEnumeratedAttributeType(Class type) {
    return EnumeratedAttribute.class.isAssignableFrom(type);
}

private void appendEnumeratedAttribute(StringBuffer sb, Class type) {
    try {
        EnumeratedAttribute ea = (EnumeratedAttribute) type.newInstance();
        String[] values = ea.getValues();
        if (values == null || values.length == 0 || !areNmtokens(values)) {
            sb.append("CDATA ");
        } else {
            appendAttributeValues(sb, values);
        }
    } catch (InstantiationException | IllegalAccessException e) {
        sb.append("CDATA ");
    }
}

private boolean isEnumType(Class type) {
    return type.getSuperclass() != null && type.getSuperclass().getName().equals("java.lang.Enum");
}

private void appendEnumAttribute(StringBuffer sb, Class type) {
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

private void appendAttributeValues(StringBuffer sb, String[] values) {
    sb.append("(");
    for (int i = 0; i < values.length; i++) {
        if (i != 0) {
            sb.append(" | ");
        }
        sb.append(values[i]);
    }
    sb.append(") ");
}

private void appendEnumValues(StringBuffer sb, Class type, Object[] values) throws Exception {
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