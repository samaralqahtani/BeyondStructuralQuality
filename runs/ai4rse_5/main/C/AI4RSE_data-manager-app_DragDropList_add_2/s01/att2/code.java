public void add(int index, T item) {
  Objects.requireNonNull(item);
  validateInsertionIndex(index);

  if (isExistingItemAt(index, item)) {
    return;
  }

  DragDropItem<T> constructedItem = new DragDropItem<>(item);
  insertAt(index, constructedItem);
  updateDraggable();
  registerDropListeners(constructedItem);
  registerDragListeners(constructedItem);
}

private void validateInsertionIndex(int index) {
  if (index < 0 || index > items.size()) {
    throw new IndexOutOfBoundsException("Index out of bounds");
  }
}

private boolean isExistingItemAt(int index, T item) {
  return index > 0 && index < items.size() && getAt(index) == item;
}

private void insertAt(int index, DragDropItem<T> item) {
  if (index == 0) {
    items.addFirst(item);
    getContent().addComponentAsFirst(item);
    return;
  }

  if (index == items.size()) {
    items.add(item);
    getContent().add(item);
    item.setDropAfterEnabled(true);
    return;
  }

  DragDropItem<T> currentItem = items.get(index);
  int componentIndex = getContent().indexOf(currentItem);
  items.add(index, item);
  getContent().addComponentAtIndex(componentIndex, item);
}

private void registerDropListeners(DragDropItem<T> item) {
  item.addDropBeforeListener(event ->
      event.getDragSourceComponent().ifPresent(
          source -> moveIfCompatible(source, event.getComponent(), 0)));

  item.addDropAfterListener(event ->
      event.getDragSourceComponent().ifPresent(
          source -> moveIfCompatible(source, event.getComponent(), 1)));
}

private void moveIfCompatible(Object source, Object target, int positionOffset) {
  DragDropItem<T> sourceItem = compatibleItem(source);
  DragDropItem<T> targetItem = compatibleItem(target);

  if (sourceItem == null || targetItem == null) {
    return;
  }

  int dropPosition = items.indexOf(targetItem) + positionOffset;
  move(dropPosition, sourceItem);
}

@SuppressWarnings("unchecked")
private DragDropItem<T> compatibleItem(Object candidate) {
  if (!(candidate instanceof DragDropList.DragDropItem<?> dragDropItem)) {
    return null;
  }

  if (!itemClazz.equals(dragDropItem.getItem().getClass())) {
    return null;
  }

  return (DragDropItem<T>) dragDropItem;
}

private void registerDragListeners(DragDropItem<T> item) {
  item.addDragStartListener(event -> handleDragStart(event.getComponent()));
  item.addDragEndListener(event -> handleDragEnd(event.getComponent()));
}

private void handleDragStart(DragDropItem<T> draggedItem) {
  items.forEach(item -> item.setDropActive(true));

  int draggedIndex = items.indexOf(draggedItem);
  disableAdjacentDropTargets(draggedIndex);

  draggedItem.setDropActive(false);
  draggedItem.setClassName(INVISIBLE_CSS, true);
}

private void disableAdjacentDropTargets(int draggedIndex) {
  if (draggedIndex > 0) {
    items.get(draggedIndex - 1).setDropAfterEnabled(false);
  }

  if (draggedIndex < items.size() - 1) {
    items.get(draggedIndex + 1).setDropBeforeEnabled(false);
  }
}

private void handleDragEnd(DragDropItem<T> draggedItem) {
  items.forEach(item -> item.setDropActive(false));
  draggedItem.setClassName(INVISIBLE_CSS, false);
  updateDropTargets();
}