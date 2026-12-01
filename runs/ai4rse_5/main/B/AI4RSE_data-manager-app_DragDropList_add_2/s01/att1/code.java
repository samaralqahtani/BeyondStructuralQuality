public void add(int index, T item) {
  Objects.requireNonNull(item);
  validateInsertionIndex(index);

  if (isExistingItemAt(index, item)) {
    return;
  }

  var constructedItem = new DragDropItem<>(item);
  insertItem(index, constructedItem);
  updateDraggable();
  configureDropListeners(constructedItem);
  configureDragListeners(constructedItem);
}

private void validateInsertionIndex(int index) {
  if (index < 0 || index > items.size()) {
    throw new IndexOutOfBoundsException("Index out of bounds");
  }
}

private boolean isExistingItemAt(int index, T item) {
  return index > 0 && index < items.size() && getAt(index) == item;
}

private void insertItem(int index, DragDropItem<T> item) {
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

  var currentItem = items.get(index);
  int componentIndex = getContent().indexOf(currentItem);
  items.add(index, item);
  getContent().addComponentAtIndex(componentIndex, item);
}

private void configureDropListeners(DragDropItem<T> item) {
  item.addDropBeforeListener(event ->
      event.getDragSourceComponent().ifPresent(source ->
          moveDroppedItem(source, event.getComponent(), 0)));

  item.addDropAfterListener(event ->
      event.getDragSourceComponent().ifPresent(source ->
          moveDroppedItem(source, event.getComponent(), 1)));
}

@SuppressWarnings("unchecked")
private void moveDroppedItem(Object source, Object target, int positionOffset) {
  if (!(source instanceof DragDropList.DragDropItem<?> sourceItem)
      || !(target instanceof DragDropList.DragDropItem<?> targetItem)
      || !hasExpectedItemType(sourceItem)
      || !hasExpectedItemType(targetItem)) {
    return;
  }

  int dropPosition = items.indexOf(targetItem) + positionOffset;
  move(dropPosition, (DragDropItem<T>) sourceItem);
}

private boolean hasExpectedItemType(DragDropList.DragDropItem<?> item) {
  return itemClazz.equals(item.getItem().getClass());
}

private void configureDragListeners(DragDropItem<T> item) {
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