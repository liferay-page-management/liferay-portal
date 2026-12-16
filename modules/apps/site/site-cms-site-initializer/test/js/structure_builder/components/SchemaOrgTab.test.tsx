/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

// eslint-disable-next-line @liferay/portal/no-cross-module-deep-import
import {checkAccessibility} from '@liferay/layout-js-components-web/test/__lib__/index';
import {render, screen, within} from '@testing-library/react';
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
									name: 'address',
									properties: [
										{
											fieldTypes: ['text'],
											name: 'addressLocality',
										},
									],
									type: 'PostalAddress',
								},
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
const TITLE = {...buildField('Title'), required: true};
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

	it('lists the required properties first and warns while they are unmapped', () => {
		renderComponent({
			mappings: {name: {fieldUuid: TITLE.uuid}},
			type: 'Event',
		});

		expect(
			screen
				.getAllByRole<HTMLButtonElement>('combobox')
				.map((picker) => picker.labels[0].textContent)
		).toEqual([
			'schema.org-type',
			'namerequired',
			'addressLocality',
			'namerequired',
			'startDaterequired',
			'description',
			'image',
			'name',
		]);

		expect(screen.queryByText('mapping-required')).not.toBeInTheDocument();

		expect(
			screen.getByText('map-all-required-properties')
		).toBeInTheDocument();
		expect(
			screen.getByText(
				'without-them-entries-of-x-will-not-appear-as-event-rich-results the-json-ld-is-still-generated-with-the-properties-that-are-mapped'
			)
		).toBeInTheDocument();
	});

	it('asks for the mapping of a required property once its picker is closed without a selection', async () => {
		renderComponent({mappings: {}, type: 'Event'});

		const closePickerWithoutSelection = async (name: string) => {
			await userEvent.click(screen.getByRole('combobox', {name}));
			await userEvent.keyboard('{Escape}');
		};

		await closePickerWithoutSelection('description');
		await closePickerWithoutSelection('startDate required');

		expect(
			screen.getByRole('combobox', {name: 'startDate required'})
		).toHaveAccessibleDescription('mapping-required');
		expect(
			screen.getByLabelText('description')
		).not.toHaveAccessibleDescription();
	});

	it('warns while a required property of a nested type is unmapped', () => {
		renderComponent({
			mappings: {
				name: {fieldUuid: TITLE.uuid},
				startDate: {fieldUuid: START.uuid},
			},
			type: 'Event',
		});

		expect(
			screen.getByText('map-all-required-properties')
		).toBeInTheDocument();
	});

	it('stops asking for mappings once every required property is mapped', () => {
		renderComponent({
			mappings: {
				'location.name': {fieldUuid: VENUE.uuid},
				'name': {fieldUuid: TITLE.uuid},
				'startDate': {fieldUuid: START.uuid},
			},
			type: 'Event',
		});

		expect(
			screen.queryByText('map-all-required-properties')
		).not.toBeInTheDocument();
		expect(screen.queryByText('mapping-required')).not.toBeInTheDocument();
	});

	it('offers only the fields compatible with each property', async () => {
		renderComponent({mappings: {}, type: 'Event'});

		const getFieldLabels = async (name: string) => {
			await userEvent.click(screen.getByRole('combobox', {name}));

			const labels = screen
				.getAllByRole('option')
				.map((option) => option.textContent);

			await userEvent.keyboard('{Escape}');

			return labels;
		};

		expect(await getFieldLabels('startDate required')).toEqual([
			'-- unmapped --',
			'Start',
		]);
		expect(await getFieldLabels('image')).toEqual([
			'-- unmapped --',
			'Cover',
		]);
		expect(await getFieldLabels('description')).toEqual([
			'-- unmapped --',
			'Titlerequired',
			'Venue',
		]);
	});

	it('marks the required field in the picker once it is mapped', () => {
		renderComponent({
			mappings: {
				description: {fieldUuid: TITLE.uuid},
				name: {fieldUuid: VENUE.uuid},
			},
			type: 'Event',
		});

		expect(screen.getByLabelText('description')).toHaveTextContent(
			'Titlerequired'
		);
		expect(
			screen.getByRole('combobox', {name: 'name required'})
		).toHaveTextContent(/^Venue$/);
	});

	it('shows as mapped only the properties mapped to a field', () => {
		renderComponent({
			mappings: {startDate: {fieldUuid: START.uuid}},
			type: 'Event',
		});

		const mappedRows = screen
			.getAllByRole('listitem')
			.filter((row) => within(row).queryByText('mapped'));

		expect(mappedRows).toHaveLength(1);
		expect(
			within(mappedRows[0]).getByRole('combobox', {
				name: 'startDate required',
			})
		).toBeInTheDocument();
	});

	it('maps a property to a field and unmaps it', async () => {
		const {dispatch} = renderComponent({
			mappings: {startDate: {fieldUuid: START.uuid}},
			type: 'Event',
		});

		await userEvent.click(screen.getByLabelText('image'));
		await userEvent.click(screen.getByRole('option', {name: 'Cover'}));

		expect(dispatch).toHaveBeenLastCalledWith({
			mapping: {fieldUuid: COVER.uuid},
			propertyPath: 'image',
			type: 'set-schema-org-mapping',
		});

		await userEvent.click(
			screen.getByRole('combobox', {name: 'startDate required'})
		);
		await userEvent.click(
			screen.getByRole('option', {name: '-- unmapped --'})
		);

		expect(dispatch).toHaveBeenLastCalledWith({
			mapping: undefined,
			propertyPath: 'startDate',
			type: 'set-schema-org-mapping',
		});
	});

	it('ignores the current option of a property when it is chosen again', async () => {
		const {dispatch} = renderComponent({
			mappings: {image: {fieldUuid: COVER.uuid}},
			type: 'Event',
		});

		await userEvent.click(screen.getByLabelText('image'));
		await userEvent.click(screen.getByRole('option', {name: 'Cover'}));

		await userEvent.click(screen.getByLabelText('description'));
		await userEvent.click(
			screen.getByRole('option', {name: '-- unmapped --'})
		);

		expect(dispatch).not.toHaveBeenCalled();
	});

	it('maps the properties of a nested type under their parent', async () => {
		const {dispatch} = renderComponent({mappings: {}, type: 'Event'});

		expect(screen.getByText('Organization')).toBeInTheDocument();

		await userEvent.click(
			screen.getByRole('combobox', {name: 'organizer name'})
		);
		await userEvent.click(screen.getByRole('option', {name: 'Venue'}));

		expect(dispatch).toHaveBeenCalledWith({
			mapping: {fieldUuid: VENUE.uuid},
			propertyPath: 'organizer.name',
			type: 'set-schema-org-mapping',
		});
	});

	it('maps the properties of a type nested in another nested type', async () => {
		const {dispatch} = renderComponent({mappings: {}, type: 'Event'});

		expect(screen.getByText('PostalAddress')).toBeInTheDocument();

		await userEvent.click(
			screen.getByRole('combobox', {
				name: 'location address addressLocality',
			})
		);
		await userEvent.click(screen.getByRole('option', {name: 'Venue'}));

		expect(dispatch).toHaveBeenCalledWith({
			mapping: {fieldUuid: VENUE.uuid},
			propertyPath: 'location.address.addressLocality',
			type: 'set-schema-org-mapping',
		});
	});

	it('announces as required only the required property, not the types it is nested in', () => {
		renderComponent({mappings: {}, type: 'Event'});

		expect(
			screen.getByRole('combobox', {name: 'location name required'})
		).toBeInTheDocument();
	});

	it('shows a system property as generated instead of mappable', () => {
		renderComponent({mappings: {}, type: 'Event'});

		expect(
			screen.getByText(
				'this-value-is-generated-from-the-default-display-page'
			)
		).toBeInTheDocument();
		expect(screen.queryByLabelText('url')).not.toBeInTheDocument();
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

	it('changes the type without confirmation when the mapped fields no longer exist', async () => {
		const {dispatch} = renderComponent({
			mappings: {image: {fieldUuid: getUuid()}},
			type: 'Event',
		});

		await selectType('Article');

		expect(openConfirmModal).not.toHaveBeenCalled();
		expect(dispatch).toHaveBeenCalledWith({
			schemaOrgData: {mappings: {}, type: 'Article'},
			type: 'set-schema-org-data',
		});
	});

	it('has no accessibility violations', async () => {
		const {container} = renderComponent({
			mappings: {name: {fieldUuid: TITLE.uuid}},
			type: 'Event',
		});

		await checkAccessibility({bestPractices: true, context: container});
	});
});
