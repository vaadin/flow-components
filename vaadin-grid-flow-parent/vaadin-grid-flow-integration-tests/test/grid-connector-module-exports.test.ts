import { expect } from 'chai';
import { fixtureSync, nextFrame } from '@vaadin/testing-helpers';
import { getBodyCellText, getBodyRowCount, getHeaderCellContent, init } from './shared.js';
import type { FlowGrid, FlowTreeGrid } from './shared.js';
import type { GridColumn } from '@vaadin/grid/vaadin-grid-column.js';
import * as gridConnector from '../frontend/generated/jar-resources/vaadin-grid/gridConnector.ts';
import * as treeGridConnector from '../frontend/generated/jar-resources/vaadin-grid/treeGridConnector.ts';

describe('grid connector module exports', () => {
  it('should ignore a grid that was no longer attached', () => {
    expect(() => gridConnector.initLazy(null)).not.to.throw();
    expect(() => treeGridConnector.initLazy(null)).not.to.throw();
  });

  describe('grid', () => {
    let grid: FlowGrid;
    let column: GridColumn;

    beforeEach(() => {
      grid = fixtureSync(`
        <vaadin-grid>
          <vaadin-grid-column path="name"></vaadin-grid-column>
        </vaadin-grid>
      `);
      column = grid.querySelector('vaadin-grid-column')!;
      init(grid, gridConnector);
    });

    it('should render the items sent through the exports', async () => {
      gridConnector.updateSize(grid, 2);
      gridConnector.set(grid, 0, [
        { key: '0', name: 'Item 0' },
        { key: '1', name: 'Item 1' }
      ]);
      gridConnector.confirm(grid, 0);
      await nextFrame();

      expect(getBodyRowCount(grid)).to.equal(2);
      expect(getBodyCellText(grid, 1, 0)).to.equal('Item 1');
    });

    it('should render the header content sent through the export', async () => {
      gridConnector.setHeaderRenderer(grid, column, 'Name', false, null);
      await nextFrame();

      expect(getHeaderCellContent(column).textContent).to.equal('Name');
    });
  });

  describe('tree grid', () => {
    it('should install the grid connector', () => {
      const treeGrid = fixtureSync('<vaadin-grid></vaadin-grid>') as FlowTreeGrid;

      init(treeGrid, treeGridConnector);

      expect(treeGrid.$connector).to.be.instanceOf(gridConnector.GridConnector);
    });

    it('should export the grid functions that the server calls for a tree grid', () => {
      expect(treeGridConnector.reset).to.equal(gridConnector.reset);
      expect(treeGridConnector.scrollToItem).to.equal(gridConnector.scrollToItem);
    });
  });
});
