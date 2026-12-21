/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import {ObjectDefinition} from '../../../../src/main/resources/META-INF/resources/js/common/types/ObjectDefinition';
import {
	RepeatableGroup,
	Structure,
	StructureChild,
} from '../../../../src/main/resources/META-INF/resources/js/structure_builder/types/Structure';
import {Field} from '../../../../src/main/resources/META-INF/resources/js/structure_builder/utils/field';
import getUuid from '../../../../src/main/resources/META-INF/resources/js/structure_builder/utils/getUuid';
import {
	buildStructuredData,
	getCompatibleMappings,
	getSchemaOrgData,
} from '../../../../src/main/resources/META-INF/resources/js/structure_builder/utils/schemaOrgData';

const STRUCTURE_UUID = getUuid();

function buildField(name: string, parent = STRUCTURE_UUID): Field {
	return {
		erc: `${name}-erc`,
		indexableConfig: {indexed: false},
		label: {en_US: name},
		localized: false,
		locked: false,
		name,
		parent,
		required: false,
		settings: {},
		type: 'text',
		uuid: getUuid(),
	};
}

function buildRepeatableGroup(fields: Field[]): RepeatableGroup {
	return {
		children: getChildren(fields),
		erc: 'group-erc',
		isRepeatable: true,
		label: {en_US: 'Group'},
		name: 'group',
		parent: STRUCTURE_UUID,
		relationshipERC: 'group-relationship-erc',
		relationshipName: 'groupRelationship',
		type: 'group',
		uuid: getUuid(),
	};
}

function getChildren(children: StructureChild[]): Structure['children'] {
	return new Map(children.map((child) => [child.uuid, child]));
}

function getObjectDefinition(
	structuredData: ObjectDefinition['structuredData']
) {
	return {structuredData} as ObjectDefinition;
}

describe('buildStructuredData', () => {
	it('Sends a mapped field by its name', () => {
		const title = buildField('title');

		expect(
			buildStructuredData({
				children: getChildren([title]),
				properties: [],
				schemaOrgData: {
					mappings: {name: {fieldUuid: title.uuid}},
					type: 'Event',
				},
			})
		).toEqual({
			structuredDataProperties: [{fieldKey: 'title', name: 'name'}],
			type: 'Event',
		});
	});

	it('Sends the current name of a field renamed after it was mapped', () => {
		const title = buildField('title');

		const schemaOrgData = {
			mappings: {name: {fieldUuid: title.uuid}},
			type: 'Event',
		};

		expect(
			buildStructuredData({
				children: getChildren([{...title, name: 'headline'}]),
				properties: [],
				schemaOrgData,
			})
		).toEqual({
			structuredDataProperties: [{fieldKey: 'headline', name: 'name'}],
			type: 'Event',
		});
	});

	it('Groups nested properties under their parent with its type', () => {
		const city = buildField('city');
		const country = buildField('country');
		const venue = buildField('venue');

		expect(
			buildStructuredData({
				children: getChildren([city, country, venue]),
				properties: [
					{
						name: 'location',
						properties: [
							{
								name: 'address',
								properties: [
									{
										fieldTypes: ['text'],
										name: 'addressCountry',
									},
									{
										fieldTypes: ['text'],
										name: 'addressLocality',
									},
								],
								type: 'PostalAddress',
							},
							{fieldTypes: ['text'], name: 'name'},
						],
						type: 'Place',
					},
				],
				schemaOrgData: {
					mappings: {
						'location.address.addressCountry': {
							fieldUuid: country.uuid,
						},
						'location.address.addressLocality': {
							fieldUuid: city.uuid,
						},
						'location.name': {fieldUuid: venue.uuid},
					},
					type: 'Event',
				},
			})
		).toEqual({
			structuredDataProperties: [
				{
					name: 'location',
					structuredDataProperties: [
						{
							name: 'address',
							structuredDataProperties: [
								{fieldKey: 'country', name: 'addressCountry'},
								{fieldKey: 'city', name: 'addressLocality'},
							],
							type: 'PostalAddress',
						},
						{fieldKey: 'venue', name: 'name'},
					],
					type: 'Place',
				},
			],
			type: 'Event',
		});
	});

	it('Leaves out the properties without a field of the structure', () => {
		const nested = buildField('nested');
		const title = buildField('title');

		expect(
			buildStructuredData({
				children: getChildren([title, buildRepeatableGroup([nested])]),
				properties: [],
				schemaOrgData: {
					mappings: {
						'location.name': {fieldUuid: getUuid()},
						'name': {fieldUuid: title.uuid},
						'organizer.name': {fieldUuid: nested.uuid},
					},
					type: 'Event',
				},
			})
		).toEqual({
			structuredDataProperties: [{fieldKey: 'title', name: 'name'}],
			type: 'Event',
		});
	});
});

describe('getCompatibleMappings', () => {
	it('Keeps only the mappings the properties of the new type accept', () => {
		const summary = {...buildField('summary'), type: 'long-text'} as Field;
		const title = buildField('title');

		expect(
			getCompatibleMappings({
				children: getChildren([summary, title]),
				mappings: {
					'brand.name': {fieldUuid: title.uuid},
					'description': {fieldUuid: title.uuid},
					'eventStatus': {fieldUuid: title.uuid},
					'name': {fieldUuid: summary.uuid},
					'offers': {fieldUuid: title.uuid},
					'sku': {fieldUuid: getUuid()},
					'url': {fieldUuid: title.uuid},
				},
				properties: [
					{
						name: 'brand',
						properties: [{fieldTypes: ['text'], name: 'name'}],
						type: 'Brand',
					},
					{fieldTypes: ['html', 'text'], name: 'description'},
					{fieldTypes: ['text'], name: 'name'},
					{
						name: 'offers',
						properties: [{fieldTypes: ['number'], name: 'price'}],
						type: 'Offer',
					},
					{fieldTypes: ['text'], name: 'sku'},
					{name: 'url', system: true},
				],
			})
		).toEqual({
			'brand.name': {fieldUuid: title.uuid},
			'description': {fieldUuid: title.uuid},
		});
	});
});

describe('getSchemaOrgData', () => {
	it('Returns nothing for a definition without a Schema.org type', () => {
		expect(
			getSchemaOrgData({
				children: getChildren([]),
				objectDefinition: getObjectDefinition(undefined),
			})
		).toBeUndefined();
	});

	it('Restores the mapped fields of every level', () => {
		const country = buildField('country');
		const title = buildField('title');

		expect(
			getSchemaOrgData({
				children: getChildren([country, title]),
				objectDefinition: getObjectDefinition({
					structuredDataProperties: [
						{
							name: 'location',
							structuredDataProperties: [
								{
									name: 'address',
									structuredDataProperties: [
										{
											fieldKey: 'country',
											name: 'addressCountry',
										},
									],
									type: 'PostalAddress',
								},
							],
							type: 'Place',
						},
						{fieldKey: 'title', name: 'name'},
					],
					type: 'Event',
				}),
			})
		).toEqual({
			mappings: {
				'location.address.addressCountry': {fieldUuid: country.uuid},
				'name': {fieldUuid: title.uuid},
			},
			type: 'Event',
		});
	});

	it('Treats a property mapped to a field that no longer exists as unmapped', () => {
		expect(
			getSchemaOrgData({
				children: getChildren([]),
				objectDefinition: getObjectDefinition({
					structuredDataProperties: [
						{fieldKey: 'deleted', name: 'name'},
					],
					type: 'Event',
				}),
			})
		).toEqual({mappings: {}, type: 'Event'});
	});
});
