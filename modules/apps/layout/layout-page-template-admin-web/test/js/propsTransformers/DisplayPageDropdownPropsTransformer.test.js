/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import {openModal} from 'frontend-js-components-web';

import DisplayPageDropdownPropsTransformer from '../../../src/main/resources/META-INF/resources/js/propsTransformers/DisplayPageDropdownPropsTransformer';

jest.mock('@liferay/frontend-icons-web', () => ({
	getSpritemap: () => 'spritemap',
}));

jest.mock('frontend-js-components-web', () => ({
	openConfirmModal: jest.fn(),
	openModal: jest.fn(),
	openSelectionModal: jest.fn(),
	openSimpleInputModal: jest.fn(),
}));

const PERMISSIONS_ITEM = {
	data: {
		action: 'permissionsDisplayPage',
		permissionsDisplayPageURL: 'permissionsDisplayPageURL',
	},
	label: 'permissions',
};

const PERMISSIONS_MODAL = {
	title: 'permissions',
	url: 'permissionsDisplayPageURL',
};

const transform = (props) =>
	DisplayPageDropdownPropsTransformer({
		portletNamespace: '_namespace_',
		title: 'Display Page Template',
		...props,
	});

describe('DisplayPageDropdownPropsTransformer', () => {
	beforeEach(() => {
		jest.clearAllMocks();
	});

	it('runs the action of an item of the actions menu of a card', () => {
		const {actions} = transform({actions: [PERMISSIONS_ITEM]});

		actions[0].onClick({preventDefault: jest.fn()});

		expect(openModal).toHaveBeenCalledWith(PERMISSIONS_MODAL);
	});

	it('runs the action of an item of the actions menu of a row', () => {
		const preventDefault = jest.fn();

		const {items} = transform({items: [PERMISSIONS_ITEM]});

		items[0].onClick({preventDefault});

		expect(preventDefault).toHaveBeenCalled();
		expect(openModal).toHaveBeenCalledWith(PERMISSIONS_MODAL);
	});

	it('runs the action of an item inside a submenu of a row', () => {
		const {items} = transform({
			items: [{items: [PERMISSIONS_ITEM], label: 'make-a-copy'}],
		});

		items[0].items[0].onClick({preventDefault: jest.fn()});

		expect(openModal).toHaveBeenCalledWith(PERMISSIONS_MODAL);
	});

	it('leaves the links of a row menu to the browser', () => {
		const preventDefault = jest.fn();

		const {items} = transform({
			items: [{href: 'editURL', label: 'edit'}],
		});

		items[0].onClick({preventDefault});

		expect(preventDefault).not.toHaveBeenCalled();
		expect(openModal).not.toHaveBeenCalled();
	});
});
