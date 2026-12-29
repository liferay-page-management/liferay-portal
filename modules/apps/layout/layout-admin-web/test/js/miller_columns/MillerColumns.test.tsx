/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import '@testing-library/jest-dom';
import {
	act,
	createEvent,
	fireEvent,
	render,
	screen,
} from '@testing-library/react';
import React from 'react';

// @ts-ignore

import MillerColumns from '../../../src/main/resources/META-INF/resources/js/miller_columns/MillerColumns';
import {
	LayoutColumns,
	LayoutColumnsContext,
} from '../../../src/main/resources/META-INF/resources/js/miller_columns/contexts/LayoutColumnsContext';

function dragToColumn(
	container: HTMLElement,
	title: string,
	columnIndex: number,
	onDragStart = () => {}
) {
	jest.useFakeTimers();

	const dataTransfer = {
		dropEffect: '',
		getData: jest.fn(),
		setData: jest.fn(),
		setDragImage: jest.fn(),
		types: [],
	};

	const fire = (
		type: 'dragEnter' | 'dragOver' | 'dragStart' | 'drop',
		element: Element
	) => {
		const event = createEvent[type](element);

		Object.assign(event, {dataTransfer});

		act(() => {
			fireEvent(element, event);

			jest.runOnlyPendingTimers();
		});
	};

	const item = Array.from(
		container.querySelectorAll('.miller-columns-item')
	).find((element) => element.textContent?.includes(title))!;

	fire('dragStart', item);

	onDragStart();

	const column = container.querySelectorAll('.miller-columns-col')[
		columnIndex
	];

	fire('dragEnter', column);
	fire('dragOver', column);
	fire('drop', column);

	jest.useRealTimers();
}

function getPage(id: string, props = {}) {
	return {
		draggable: true,
		hasGuestViewPermission: true,
		id,
		key: id,
		parentable: true,
		title: `Page ${id}`,
		url: `http://localhost/${id}`,
		viewUrl: `http://localhost/${id}`,
		...props,
	};
}

function renderMillerColumns(layoutColumns: object[][]) {
	const saveData = jest.fn();
	const searchContainer = {on: jest.fn()};

	const getComponent = (layoutColumns: object[][]) => (
		<LayoutColumnsContext.Provider
			value={{
				layoutColumns: layoutColumns as LayoutColumns,
				setLayoutColumns: jest.fn(),
			}}
		>
			<MillerColumns
				createPageTemplateURL=""
				getItemActionsURL="http://localhost/actions"
				getItemChildren={jest.fn()}
				getPageTemplateCollectionsURL=""
				isLayoutSetPrototype={false}
				namespace="_namespace_"
				rtl={false}
				saveData={saveData}
				searchContainer={searchContainer}
			/>
		</LayoutColumnsContext.Provider>
	);

	const {container, rerender} = render(getComponent(layoutColumns));

	return {
		checkPage: (id: string) => {
			const [, onRowToggled] = searchContainer.on.mock.calls[0];

			act(() =>
				onRowToggled({
					elements: {
						allElements: {_nodes: [{checked: true, value: id}]},
					},
				})
			);
		},
		container,
		saveData,
		updateColumns: (layoutColumns: object[][]) =>
			rerender(getComponent(layoutColumns)),
	};
}

describe('MillerColumns', () => {
	beforeAll(() => {
		Liferay.Browser = {
			...Liferay.Browser,
			isChrome: () => true,
			isSafari: () => false,
		} as typeof Liferay.Browser;

		(Liferay.Language as {direction: Record<string, string>}).direction = {
			en_US: 'ltr',
		};
	});

	it('moves a page to the end of the column of its parent', () => {
		const {container, saveData} = renderMillerColumns([
			[getPage('1', {active: true, hasChild: true})],
			[getPage('2')],
		]);

		dragToColumn(container, 'Page 2', 0);

		expect(saveData).toHaveBeenCalledWith(
			[{plid: '2', position: 1}],
			undefined,
			'http://localhost/2'
		);
	});

	it('moves a page to an empty column', () => {
		const {container, saveData} = renderMillerColumns([
			[getPage('1', {active: true}), getPage('2')],
		]);

		dragToColumn(container, 'Page 2', 1);

		expect(saveData).toHaveBeenCalledWith(
			[expect.objectContaining({plid: '2'})],
			'1',
			'http://localhost/2'
		);
	});

	it('moves a checked page to an empty column that opens during the drag', () => {
		const {checkPage, container, saveData, updateColumns} =
			renderMillerColumns([
				[getPage('1'), getPage('2', {active: true, hasChild: true})],
				[getPage('3', {active: true, hasChild: true})],
				[getPage('4')],
			]);

		checkPage('4');

		dragToColumn(container, 'Page 4', 1, () =>
			updateColumns([
				[getPage('1', {active: true}), getPage('2', {hasChild: true})],
				[],
			])
		);

		expect(saveData).toHaveBeenCalledWith(
			[expect.objectContaining({plid: '4'})],
			'1',
			'http://localhost/4'
		);

		expect(screen.queryByText('Page 4')).not.toBeInTheDocument();
	});

	it('does not move a page to the empty column of a page that cannot have children', () => {
		const {container, saveData} = renderMillerColumns([
			[getPage('1', {active: true, parentable: false}), getPage('2')],
		]);

		dragToColumn(container, 'Page 2', 1);

		expect(saveData).not.toHaveBeenCalled();
	});

	it('does not move a page to a column of its descendants', () => {
		const {container, saveData} = renderMillerColumns([
			[getPage('1', {active: true, hasChild: true})],
			[getPage('2', {active: true, hasChild: true})],
			[getPage('3')],
		]);

		dragToColumn(container, 'Page 1', 1);
		dragToColumn(container, 'Page 1', 2);

		expect(saveData).not.toHaveBeenCalled();
	});

	it('does not move a page to its own empty column', () => {
		const {container, saveData} = renderMillerColumns([
			[getPage('1', {active: true})],
		]);

		dragToColumn(container, 'Page 1', 1);

		expect(saveData).not.toHaveBeenCalled();
	});

	it('does not move the last page of a column to the end of the same column', () => {
		const {container, saveData} = renderMillerColumns([
			[getPage('1'), getPage('2', {active: true})],
		]);

		dragToColumn(container, 'Page 2', 0);

		expect(saveData).not.toHaveBeenCalled();
	});

	it('does not move a page to the column of the page sets', () => {
		const {container, saveData} = renderMillerColumns([
			[
				getPage('0', {
					active: true,
					draggable: undefined,
					hasChild: true,
					key: 'public-pages',
					parentable: undefined,
					title: 'Public Pages',
				}),
			],
			[getPage('1')],
		]);

		dragToColumn(container, 'Page 1', 0);

		expect(saveData).not.toHaveBeenCalled();
	});
});
