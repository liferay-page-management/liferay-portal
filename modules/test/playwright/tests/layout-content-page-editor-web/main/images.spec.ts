/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import {Page, expect, mergeTests} from '@playwright/test';
import {createReadStream} from 'fs';
import path from 'path';

import {apiHelpersTest} from '../../../fixtures/apiHelpersTest';
import {featureFlagsTest} from '../../../fixtures/featureFlagsTest';
import {isolatedSiteTest} from '../../../fixtures/isolatedSiteTest';
import {loginTest} from '../../../fixtures/loginTest';
import {pageEditorPagesTest} from '../../../fixtures/pageEditorPagesTest';
import {pageManagementSiteTest} from '../../../fixtures/pageManagementSiteTest';
import {clickAndExpectToBeHidden} from '../../../utils/clickAndExpectToBeHidden';
import {getRandomInt} from '../../../utils/getRandomInt';
import getRandomString from '../../../utils/getRandomString';
import getDataStructureDefinition from '../../journal-web/main/utils/getDataStructureDefinition';
import getCollectionDefinition from './utils/getCollectionDefinition';
import getFragmentDefinition from './utils/getFragmentDefinition';
import getPageDefinition from './utils/getPageDefinition';

const test = mergeTests(
	apiHelpersTest,
	featureFlagsTest({
		'LPS-178052': {enabled: true},
	}),
	isolatedSiteTest,
	loginTest(),
	pageEditorPagesTest,
	pageManagementSiteTest
);

function getImageWidth(page: Page) {
	return page
		.locator('[data-lfr-editable-id="image-square"]')
		.evaluate((element: HTMLImageElement) => element.naturalWidth);
}

test('Allow changing image resolution with direct selection', async ({
	apiHelpers,
	page,
	pageEditorPage,
	pageManagementSite,
}) => {

	// Create a page with a image fragment

	const imageId = getRandomString();

	const imageFragment = getFragmentDefinition({
		id: imageId,
		key: 'BASIC_COMPONENT-image',
	});

	const layout = await apiHelpers.headlessDelivery.createSitePage({
		pageDefinition: getPageDefinition([imageFragment]),
		siteId: pageManagementSite.id,
		title: getRandomString(),
	});

	await pageEditorPage.goto(layout, pageManagementSite.friendlyUrlPath);

	// Select the image directly

	await pageEditorPage.selectDirectImage(
		'high_resolution_photo.jpg',
		imageId
	);

	// Check that all the options are available

	expect(page.getByText('Auto', {exact: true})).toBeAttached();
	expect(page.getByText('Preview-1000x0')).toBeAttached();
	expect(page.getByText('Thumbnail-300x300')).toBeAttached();

	// Change the resolution in another viewport

	const autoWidth = await getImageWidth(page);

	await page.getByLabel('Resolution').selectOption('Thumbnail-300x300');

	await pageEditorPage.waitForChangesSaved();

	const nextWidth = await getImageWidth(page);

	// Check that the width is lower in smaller viewports and that it is the size of the thumbnail

	expect(autoWidth).toBeGreaterThan(nextWidth);
	expect(nextWidth).toBe(300);
});

test('Allow changing image resolution with mapping selection', async ({
	apiHelpers,
	page,
	pageEditorPage,
	pageManagementSite,
}) => {

	// Create a page with a image fragment

	const imageId = getRandomString();

	const imageFragment = getFragmentDefinition({
		id: imageId,
		key: 'BASIC_COMPONENT-image',
	});

	const layout = await apiHelpers.headlessDelivery.createSitePage({
		pageDefinition: getPageDefinition([imageFragment]),
		siteId: pageManagementSite.id,
		title: getRandomString(),
	});

	await pageEditorPage.goto(layout, pageManagementSite.friendlyUrlPath);

	// Map the editable to a document

	await pageEditorPage.selectEditable(imageId, 'image-square');

	await page.getByLabel('Source Selection').selectOption('Mapping');

	await pageEditorPage.setMappingConfiguration({
		mapping: {
			entity: 'Documents and Media',
			entry: 'high_resolution_photo.jpg',
			entryLocator: page
				.frameLocator('iframe[title="Select"]')
				.getByText('high_resolution_photo.jpg', {exact: false}),
			field: 'File URL',
		},
	});

	// Check that all the options are available

	expect(page.getByText('Auto', {exact: true})).toBeAttached();
	expect(page.getByText('Preview-1000x0')).toBeAttached();
	expect(page.getByText('Thumbnail-300x300')).toBeAttached();
});

test('Allow changing image resolution in other viewports', async ({
	apiHelpers,
	page,
	pageEditorPage,
	pageManagementSite,
}) => {

	// Create a page with a image fragment

	const imageId = getRandomString();

	const imageFragment = getFragmentDefinition({
		id: imageId,
		key: 'BASIC_COMPONENT-image',
	});

	const layout = await apiHelpers.headlessDelivery.createSitePage({
		pageDefinition: getPageDefinition([imageFragment]),
		siteId: pageManagementSite.id,
		title: getRandomString(),
	});

	await pageEditorPage.goto(layout, pageManagementSite.friendlyUrlPath);

	// Select the image directly

	await pageEditorPage.selectDirectImage(
		'high_resolution_photo.jpg',
		imageId
	);

	// Check that the resolution can be changed independenly in each viewport

	await pageEditorPage.switchViewport('Tablet');

	await page.getByLabel('Resolution').selectOption('Preview-1000x0');

	await pageEditorPage.waitForChangesSaved();

	expect(page.getByLabel('Resolution')).toHaveValue('Preview-1000x0');

	await pageEditorPage.switchViewport('Desktop');

	expect(page.getByLabel('Resolution')).toHaveValue('auto');
});

test(
	'Allow rotating and resizing an image via Page Content panel',
	{tag: ['@LPS-133933']},
	async ({apiHelpers, page, pageEditorPage, pageManagementSite}) => {

		// Create a page with a image fragment

		const imageId = getRandomString();

		const imageFragment = getFragmentDefinition({
			id: imageId,
			key: 'BASIC_COMPONENT-image',
		});

		const layout = await apiHelpers.headlessDelivery.createSitePage({
			pageDefinition: getPageDefinition([imageFragment]),
			siteId: pageManagementSite.id,
			title: getRandomString(),
		});

		await pageEditorPage.goto(layout, pageManagementSite.friendlyUrlPath);

		// Select the image directly

		await pageEditorPage.selectDirectImage('orange.jpg', imageId);

		// Check current width

		await page
			.getByLabel('Configuration Panel')
			.getByText('355px')
			.waitFor();

		// Go to page contents panel and edit image

		await pageEditorPage.goToSidebarTab('Page Content');

		await pageEditorPage.clickPageContentAction('Edit Image', 'orange');

		// Check image is not rotated

		await page
			.locator(
				'img[alt="The image to preview"][style*="transform: none"]'
			)
			.waitFor();

		// Rotate image

		await expect(async () => {
			await page.locator('.lexicon-icon-rotate').click();

			await expect(
				page.locator(
					'img[alt="The image to preview"][style*="transform: translate"]'
				)
			).toBeVisible({timeout: 1000});
		}).toPass();

		// Resize image

		const resizer = page.locator('.cropper-point.point-w');

		const x = await resizer.evaluate(
			(element) => element.getBoundingClientRect().x
		);

		await resizer.hover();
		await page.mouse.down();
		await page.mouse.move(x + 20, 0);
		await page.mouse.up();

		// Save

		await page.getByRole('button', {name: 'Save'}).click();

		// Check version of image

		await expect(
			page.locator('.page-editor__editable[src*="version=2.0"]')
		).toBeVisible();

		// Check width is not 355 anymore

		await pageEditorPage.deselectItem();

		await page.getByText('Select a Page Element', {exact: true}).waitFor();

		await pageEditorPage.selectEditable(imageId, 'image-square');

		await page
			.getByLabel('Configuration Panel')
			.getByText('Width:')
			.waitFor();

		await expect(
			page.getByLabel('Configuration Panel').getByText('355px')
		).not.toBeVisible();
	}
);

test(
	'Render the image description from a field of a direct image',
	{tag: '@LPD-117619'},
	async ({apiHelpers, page, pageEditorPage, site}) => {

		// Add a document with a description and a page with an image fragment

		const description = getRandomString();
		const title = getRandomString();

		const document = await apiHelpers.headlessDelivery.postDocument(
			site.id,
			createReadStream(
				path.join(__dirname, '/dependencies/file_upload_image_1.jpg')
			),
			{description, title}
		);

		const imageId = getRandomString();

		const layout = await apiHelpers.headlessDelivery.createSitePage({
			pageDefinition: getPageDefinition([
				getFragmentDefinition({
					id: imageId,
					key: 'BASIC_COMPONENT-image',
				}),
			]),
			siteId: site.id,
			title: getRandomString(),
		});

		await pageEditorPage.goto(layout, site.friendlyUrlPath);

		// Use the document description as image description

		await pageEditorPage.selectDirectImage(title, imageId);

		await page
			.getByRole('combobox', {name: 'Image Description'})
			.selectOption('field');

		await expect(page.getByRole('combobox', {name: 'Field'})).toHaveValue(
			'FileEntry_description'
		);

		await pageEditorPage.waitForChangesSaved();

		await pageEditorPage.publishPage();

		// Check that the published image renders the document description

		const pageURL = `/web${site.friendlyUrlPath}${layout.friendlyUrlPath}`;

		await page.goto(pageURL);

		const image = page.locator('[data-lfr-editable-id="image-square"]');

		await expect(image).toHaveAttribute('alt', description);

		// Update the description and check that the page renders it without
		// republishing

		const nextDescription = getRandomString();

		await apiHelpers.headlessDelivery.patchDocument({
			document: {description: nextDescription},
			documentId: document.id,
		});

		await page.goto(pageURL);

		await expect(image).toHaveAttribute('alt', nextDescription);
	}
);

test(
	'Render the image description from a localized document type field',
	{tag: '@LPD-117619'},
	async ({apiHelpers, page, pageEditorPage, site}) => {

		// Add a document type with a localized text field and a document

		const fieldName = `Text${getRandomInt()}`;

		const {dataDefinitionFields} = getDataStructureDefinition({
			defaultLanguageId: 'en_US',
			fields: [{name: fieldName}],
			name: getRandomString(),
		});

		const documentType =
			await apiHelpers.headlessDelivery.postSiteDocumentDataDefinitionType(
				site.id,
				getRandomString(),
				{
					availableLanguages: ['en-US', 'es-ES'],
					dataDefinitionFields,
				}
			);

		const englishValue = getRandomString();
		const spanishValue = getRandomString();
		const title = getRandomString();

		const document = await apiHelpers.headlessDelivery.postDocument(
			site.id,
			createReadStream(
				path.join(__dirname, '/dependencies/file_upload_image_1.jpg')
			),
			{
				documentType: {
					contentFields: [
						{
							contentFieldValue: {data: englishValue},
							contentFieldValue_i18n: {
								'en-US': {data: englishValue},
								'es-ES': {data: spanishValue},
							},
							name: fieldName,
						},
					],
					name: documentType.name,
				},
				title,
			}
		);

		const imageId = getRandomString();

		const layout = await apiHelpers.headlessDelivery.createSitePage({
			pageDefinition: getPageDefinition([
				getFragmentDefinition({
					id: imageId,
					key: 'BASIC_COMPONENT-image',
				}),
			]),
			siteId: site.id,
			title: getRandomString(),
		});

		await pageEditorPage.goto(layout, site.friendlyUrlPath);

		// Use the document type field as image description

		await pageEditorPage.selectDirectImage(title, imageId);

		await page
			.getByRole('combobox', {name: 'Image Description'})
			.selectOption('field');

		await page
			.getByRole('combobox', {name: 'Field'})
			.selectOption(`DDMStructure_${fieldName}`);

		await pageEditorPage.waitForChangesSaved();

		await pageEditorPage.publishPage();

		// Check that the published image renders the value of the page
		// language

		const pageURL = `/web${site.friendlyUrlPath}${layout.friendlyUrlPath}`;

		const image = page.locator('[data-lfr-editable-id="image-square"]');

		await page.goto(pageURL);

		await expect(image).toHaveAttribute('alt', englishValue);

		await page.goto(`/es${pageURL}`);

		await expect(image).toHaveAttribute('alt', spanishValue);

		// Empty the field and check that the image renders an empty
		// description

		await apiHelpers.headlessDelivery.patchDocument({
			document: {
				documentType: {
					contentFields: [
						{contentFieldValue: {data: ''}, name: fieldName},
					],
					name: documentType.name,
				},
			},
			documentId: document.id,
		});

		await page.goto(pageURL);

		await expect(image).toHaveAttribute('alt', '');
	}
);

test(
	'Render the image description from a field of a mapped image',
	{tag: '@LPD-117619'},
	async ({apiHelpers, page, pageEditorPage, site}) => {

		// Add a document and a page with an image fragment

		const title = getRandomString();

		await apiHelpers.headlessDelivery.postDocument(
			site.id,
			createReadStream(
				path.join(__dirname, '/dependencies/file_upload_image_1.jpg')
			),
			{title}
		);

		const imageId = getRandomString();

		const layout = await apiHelpers.headlessDelivery.createSitePage({
			pageDefinition: getPageDefinition([
				getFragmentDefinition({
					id: imageId,
					key: 'BASIC_COMPONENT-image',
				}),
			]),
			siteId: site.id,
			title: getRandomString(),
		});

		await pageEditorPage.goto(layout, site.friendlyUrlPath);

		// Map the image to the document

		await pageEditorPage.selectEditable(imageId, 'image-square');

		await page.getByLabel('Source Selection').selectOption('Mapping');

		await pageEditorPage.setMappingConfiguration({
			mapping: {
				entity: 'Documents and Media',
				entry: title,
				entryLocator: page
					.frameLocator('iframe[title="Select"]')
					.getByText(title, {exact: false}),
				field: 'File URL',
			},
		});

		// Check that only the fields are available and use the document title
		// as image description

		const imageDescriptionSelect = page.getByRole('combobox', {
			name: 'Image Description',
		});

		await expect(
			imageDescriptionSelect.getByRole('option', {name: 'Manual'})
		).not.toBeAttached();

		await imageDescriptionSelect.selectOption('FileEntry_title');

		await pageEditorPage.waitForChangesSaved();

		await pageEditorPage.publishPage();

		// Check that the published image renders the document title

		await page.goto(`/web${site.friendlyUrlPath}${layout.friendlyUrlPath}`);

		await expect(
			page.locator('[data-lfr-editable-id="image-square"]')
		).toHaveAttribute('alt', title);
	}
);

test(
	'Render the image description from a field of each collection item',
	{tag: '@LPD-117619'},
	async ({apiHelpers, page, pageEditorPage, site}) => {

		// Add two documents, a collection with them and a page with a
		// collection display

		const titles = [getRandomString(), getRandomString()];

		for (const title of titles) {
			await apiHelpers.headlessDelivery.postDocument(
				site.id,
				createReadStream(
					path.join(
						__dirname,
						'/dependencies/file_upload_image_1.jpg'
					)
				),
				{title}
			);
		}

		const dlFileEntryClassName =
			await apiHelpers.jsonWebServicesClassName.fetchClassName(
				'com.liferay.document.library.kernel.model.DLFileEntry'
			);

		const assetListEntry =
			await apiHelpers.jsonWebServicesAssetListEntry.addDynamicAssetListEntry(
				{
					groupId: site.id,
					title: getRandomString(),
					typeSettings: `anyAssetType=${dlFileEntryClassName.classNameId}`,
				}
			);

		const imageId = getRandomString();

		const layout = await apiHelpers.headlessDelivery.createSitePage({
			pageDefinition: getPageDefinition([
				getCollectionDefinition({
					classPK: Number(assetListEntry.assetListEntryId),
					id: getRandomString(),
					pageElements: [
						getFragmentDefinition({
							id: imageId,
							key: 'BASIC_COMPONENT-image',
						}),
					],
				}),
			]),
			siteId: site.id,
			title: getRandomString(),
		});

		await pageEditorPage.goto(layout, site.friendlyUrlPath);

		// Map the image to the file of the collection items

		await pageEditorPage.selectEditable(imageId, 'image-square');

		await page.getByLabel('Source Selection').selectOption('Mapping');

		await page
			.getByRole('combobox', {exact: true, name: 'Field'})
			.selectOption({label: 'File URL'});

		await pageEditorPage.waitForChangesSaved();

		// Check that only the fields are available and use the document title
		// as image description

		const imageDescriptionSelect = page.getByRole('combobox', {
			name: 'Image Description',
		});

		await expect(
			imageDescriptionSelect.getByRole('option', {name: 'Manual'})
		).not.toBeAttached();

		await imageDescriptionSelect.selectOption('FileEntry_title');

		await pageEditorPage.waitForChangesSaved();

		await pageEditorPage.publishPage();

		// Check that each published image renders the title of its document

		await page.goto(`/web${site.friendlyUrlPath}${layout.friendlyUrlPath}`);

		for (const title of titles) {
			await expect(
				page.locator(
					`[data-lfr-editable-id="image-square"][alt="${title}"]`
				)
			).toBeVisible();
		}
	}
);

test(
	'Use the manual image description when the image is selected by URL',
	{tag: '@LPD-117619'},
	async ({apiHelpers, page, pageEditorPage, site}) => {

		// Add a document and a page with an image fragment

		const description = getRandomString();
		const title = getRandomString();

		await apiHelpers.headlessDelivery.postDocument(
			site.id,
			createReadStream(
				path.join(__dirname, '/dependencies/file_upload_image_1.jpg')
			),
			{description, title}
		);

		const imageId = getRandomString();

		const layout = await apiHelpers.headlessDelivery.createSitePage({
			pageDefinition: getPageDefinition([
				getFragmentDefinition({
					id: imageId,
					key: 'BASIC_COMPONENT-image',
				}),
			]),
			siteId: site.id,
			title: getRandomString(),
		});

		await pageEditorPage.goto(layout, site.friendlyUrlPath);

		// Use the document description as image description

		await pageEditorPage.selectDirectImage(title, imageId);

		const imageDescriptionSelect = page.getByRole('combobox', {
			name: 'Image Description',
		});

		await imageDescriptionSelect.selectOption('field');

		await pageEditorPage.waitForChangesSaved();

		// Select an image by URL and check that only the manual description is
		// available

		await page.getByTitle('Change Image').click();

		const itemSelector = page.frameLocator('iframe[title="Select"]');

		await itemSelector.getByRole('link', {name: 'URL'}).click();

		await itemSelector
			.getByLabel('URL', {exact: true})
			.fill('https://www.liferay.com/image.png');

		await clickAndExpectToBeHidden({
			target: page.locator('.modal-dialog'),
			trigger: itemSelector.getByRole('button', {
				exact: true,
				name: 'Add',
			}),
		});

		await pageEditorPage.waitForChangesSaved();

		await expect(imageDescriptionSelect).not.toBeAttached();

		const manualDescription = getRandomString();

		await page
			.getByRole('textbox', {name: 'Image Description'})
			.fill(manualDescription);

		await page.getByRole('textbox', {name: 'Image Description'}).blur();

		await pageEditorPage.waitForChangesSaved();

		await pageEditorPage.publishPage();

		// Check that the published image renders the manual description

		await page.goto(`/web${site.friendlyUrlPath}${layout.friendlyUrlPath}`);

		await expect(
			page.locator('[data-lfr-editable-id="image-square"]')
		).toHaveAttribute('alt', manualDescription);
	}
);
