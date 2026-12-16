/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

// eslint-disable-next-line @liferay/portal/no-cross-module-deep-import
import {checkAccessibility} from '@liferay/layout-js-components-web/test/__lib__/index';
import {render, screen} from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import React from 'react';

import '@testing-library/jest-dom';

import SchemaOrgTab from '../../../../src/main/resources/META-INF/resources/js/structure_builder/components/settings/SchemaOrgTab';
import {Structure} from '../../../../src/main/resources/META-INF/resources/js/structure_builder/types/Structure';
import {
	Field,
	FieldType,
} from '../../../../src/main/resources/META-INF/resources/js/structure_builder/utils/field';
import getUuid from '../../../../src/main/resources/META-INF/resources/js/structure_builder/utils/getUuid';
import {MockStateProvider} from '../mocks/MockStateProvider';

jest.mock('@liferay/layout-js-components-web', () => ({
	...jest.requireActual('@liferay/layout-js-components-web'),
	openConfirmModal: jest.fn(),
}));

jest.mock(
	'../../../../src/main/resources/META-INF/resources/js/structure_builder/config',
	() => ({
		config: {
			schemaOrgTypes: [
				{
					name: 'Article',
					properties: [
						{fieldTypes: ['long-text', 'text'], name: 'headline'},
						{fieldTypes: ['file', 'image'], name: 'image'},
						{name: 'url', system: true},
					],
				},
				{
					name: 'Event',
					properties: [
						{
							fieldTypes: ['html', 'long-text', 'text'],
							name: 'description',
						},
						{fieldTypes: ['file', 'image'], name: 'image'},
						{
							name: 'location',
							properties: [
								{
									fieldTypes: ['text'],
									name: 'name',
									required: true,
								},
							],
							required: true,
							type: 'Place',
						},
						{
							fieldTypes: ['long-text', 'text'],
							name: 'name',
							required: true,
						},
						{
							name: 'organizer',
							properties: [{fieldTypes: ['text'], name: 'name'}],
							type: 'Organization',
						},
						{
							fieldTypes: ['date', 'date-time'],
							name: 'startDate',
							required: true,
						},
						{name: 'url', system: true},
					],
				},
			],
		},
	})
);

const openConfirmModal = jest.requireMock('@liferay/layout-js-components-web')
	.openConfirmModal as jest.Mock;

function buildField(label: string, type: FieldType = 'text'): Field {
	return {
		erc: `${label}-erc`,
		indexableConfig: {indexed: false},
		label: {en_US: label},
		localized: false,
		locked: false,
		name: label.toLowerCase(),
		parent: getUuid(),
		required: false,
		settings: {},
		type,
		uuid: getUuid(),
	} as Field;
}

const COVER = buildField('Cover', 'upload');
const START = buildField('Start', 'datetime');
const TITLE = buildField('Title');
const VENUE = buildField('Venue');

function renderComponent(schemaOrgData?: Structure['schemaOrgData']) {
	const dispatch = jest.fn();

	const result = render(
		<MockStateProvider
			dispatch={dispatch}
			state={{
				structure: {
					children: new Map(
						[COVER, START, TITLE, VENUE].map((field) => [
							field.uuid,
							field,
						])
					),
					label: {en_US: 'Concert'},
					schemaOrgData,
				},
			}}
		>
			<SchemaOrgTab />
		</MockStateProvider>
	);

	return {...result, dispatch};
}

async function selectType(name: string) {
	await userEvent.click(screen.getByLabelText('schema.org-type'));
	await userEvent.click(screen.getByRole('option', {name}));
}

describe('SchemaOrgTab', () => {
	beforeEach(() => {
		openConfirmModal.mockReset();
	});

	it('offers the Schema.org types and no mapping until a type is chosen', async () => {
		const {dispatch} = renderComponent();

		expect(
			screen.getByText('no-markup-is-generated-until-a-type-is-chosen')
		).toBeInTheDocument();
		expect(screen.queryByText('property-mapping')).not.toBeInTheDocument();

		expect(screen.getByLabelText('schema.org-type')).toHaveTextContent(
			'select-a-type'
		);

		await selectType('Event');

		expect(openConfirmModal).not.toHaveBeenCalled();
		expect(dispatch).toHaveBeenCalledWith({
			schemaOrgData: {mappings: {}, type: 'Event'},
			type: 'set-schema-org-data',
		});
	});

	it('shows the property mapping once a type is chosen', () => {
		renderComponent({mappings: {}, type: 'Event'});

		expect(screen.getByText('property-mapping')).toBeInTheDocument();
		expect(
			screen.queryByText('no-markup-is-generated-until-a-type-is-chosen')
		).not.toBeInTheDocument();
	});

	it('keeps the compatible mappings when the type change is confirmed', async () => {
		openConfirmModal.mockResolvedValue(true);

		const {dispatch} = renderComponent({
			mappings: {
				image: {fieldUuid: COVER.uuid},
				name: {fieldUuid: TITLE.uuid},
			},
			type: 'Event',
		});

		await selectType('Article');

		expect(openConfirmModal).toHaveBeenCalledWith(
			expect.objectContaining({
				text: 'the-mappings-of-the-properties-that-also-exist-in-the-new-type-are-kept-and-the-rest-are-discarded',
			})
		);
		expect(dispatch).toHaveBeenCalledWith({
			schemaOrgData: {
				mappings: {image: {fieldUuid: COVER.uuid}},
				type: 'Article',
			},
			type: 'set-schema-org-data',
		});
	});

	it('keeps the type and its mappings when the type change is canceled', async () => {
		openConfirmModal.mockResolvedValue(false);

		const {dispatch} = renderComponent({
			mappings: {name: {fieldUuid: TITLE.uuid}},
			type: 'Event',
		});

		await selectType('Article');

		expect(dispatch).not.toHaveBeenCalled();
		expect(screen.getByLabelText('schema.org-type')).toHaveTextContent(
			'Event'
		);
	});

	it('ignores the current type when it is chosen again', async () => {
		const {dispatch} = renderComponent({
			mappings: {name: {fieldUuid: TITLE.uuid}},
			type: 'Event',
		});

		await selectType('Event');

		expect(openConfirmModal).not.toHaveBeenCalled();
		expect(dispatch).not.toHaveBeenCalled();
	});

	it('has no accessibility violations', async () => {
		const {container} = renderComponent({
			mappings: {name: {fieldUuid: TITLE.uuid}},
			type: 'Event',
		});

		await checkAccessibility({bestPractices: true, context: container});
	});
});
