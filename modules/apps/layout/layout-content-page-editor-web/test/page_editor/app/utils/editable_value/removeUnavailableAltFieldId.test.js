/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import removeUnavailableAltFieldId from '../../../../../src/main/resources/META-INF/resources/page_editor/app/utils/editable_value/removeUnavailableAltFieldId';

jest.mock(
	'../../../../../src/main/resources/META-INF/resources/page_editor/app/config/index',
	() => ({
		config: {
			getImageDescriptionFieldsURL: 'getImageDescriptionFieldsURL',
			portletNamespace: '',
		},
	})
);

const frontendJsWebMock = jest.requireMock('frontend-js-web');

const FIELDS = {
	1: [
		{
			fields: [
				{key: 'FileEntry_title', label: 'title', type: 'text'},
				{key: 'DDMStructure_text', label: 'text', type: 'text'},
			],
			label: 'basic-information',
			name: 'basic-information',
		},
	],
	2: [
		{
			fields: [{key: 'FileEntry_title', label: 'title', type: 'text'}],
			label: 'basic-information',
			name: 'basic-information',
		},
	],
};

describe('removeUnavailableAltFieldId', () => {
	beforeEach(() => {
		frontendJsWebMock.fetch.mockImplementation((url, {body}) =>
			Promise.resolve({
				clone() {
					return this;
				},
				json: () => Promise.resolve(FIELDS[body.get('fileEntryId')]),
				status: 200,
			})
		);
	});

	afterEach(() => {
		frontendJsWebMock.fetch.mockReset();
	});

	it('keeps the field when the image of another language has it', async () => {
		const editableValue = {
			config: {altFieldId: 'DDMStructure_text'},
			en_US: {fileEntryId: '1', url: 'image-1.png'},
			es_ES: {fileEntryId: '2', url: 'image-2.png'},
		};

		expect(await removeUnavailableAltFieldId(editableValue)).toBe(
			editableValue
		);
	});

	it('removes the field when no image has it', async () => {
		expect(
			await removeUnavailableAltFieldId({
				config: {alt: {}, altFieldId: 'DDMStructure_text'},
				en_US: {fileEntryId: '2', url: 'image-2.png'},
			})
		).toEqual({
			config: {alt: {}},
			en_US: {fileEntryId: '2', url: 'image-2.png'},
		});
	});

	it('removes the field when the image is not a document', async () => {
		expect(
			await removeUnavailableAltFieldId({
				config: {altFieldId: 'FileEntry_title'},
				en_US: {url: 'https://liferay.com/image.png'},
			})
		).toEqual({
			config: {},
			en_US: {url: 'https://liferay.com/image.png'},
		});
	});

	it('keeps the field when the image fields cannot be loaded', async () => {
		frontendJsWebMock.fetch.mockImplementation(() =>
			Promise.reject(new Error())
		);

		const editableValue = {
			config: {altFieldId: 'DDMStructure_text'},
			en_US: {fileEntryId: '2', url: 'image-2.png'},
		};

		expect(await removeUnavailableAltFieldId(editableValue)).toBe(
			editableValue
		);
	});
});
